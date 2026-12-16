package com.krushimitra.utils;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Set;
import java.util.UUID;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.imageio.ImageIO;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.krushimitra.config.AppProperties;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;

/**
 * Validates sensitive farmer scheme documents (PDF, JPEG, PNG), encrypts bytes at rest
 * with AES-256-GCM, stores them in a private non-webroot folder, and supports secure deletion.
 */
@Service
public class SecureDocumentStorageService {

	private static final Logger log = LoggerFactory.getLogger(SecureDocumentStorageService.class);
	private static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L;
	private static final int GCM_IV_LENGTH = 12;
	private static final int GCM_TAG_BITS = 128;
	private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
			"application/pdf", "image/jpeg", "image/jpg", "image/png"
	);

	private final Path uploadRoot;
	private final SecretKey aesKey;
	private final SecureRandom secureRandom = new SecureRandom();

	public SecureDocumentStorageService(AppProperties appProperties) {
		this(appProperties, null);
	}

	@Autowired
	public SecureDocumentStorageService(AppProperties appProperties, Environment environment) {
		this.uploadRoot = Path.of(appProperties.getStorage().getUploadDir()).toAbsolutePath().normalize();
		this.aesKey = initKey(appProperties.getStorage().getDocumentEncryptionKey(), environment);
	}

	private SecretKey initKey(String configuredSecret, Environment environment) {
		try {
			if (StringUtils.hasText(configuredSecret)) {
				byte[] digest = MessageDigest.getInstance("SHA-256")
						.digest(configuredSecret.trim().getBytes(StandardCharsets.UTF_8));
				return new SecretKeySpec(digest, "AES");
			}
			if (environment == null || environment.acceptsProfiles(Profiles.of("dev", "test"))) {
				log.warn("DOCUMENT_ENCRYPTION_KEY is not set. Using an ephemeral AES-256 key for dev/test only (files will not decrypt after restart unless DOCUMENT_ENCRYPTION_KEY is configured).");
				KeyGenerator keyGen = KeyGenerator.getInstance("AES");
				keyGen.init(256);
				return keyGen.generateKey();
			}
			throw new IllegalStateException(
					"DOCUMENT_ENCRYPTION_KEY environment variable must be configured in production so encrypted documents and receipts remain readable across restarts.");
		} catch (GeneralSecurityException ex) {
			throw new IllegalStateException("Unable to initialize document encryption key.", ex);
		}
	}

	public StoredDocumentInfo validateEncryptAndStore(MultipartFile file, Long tenantId, Long farmerId) {
		if (file == null || file.isEmpty()) {
			throw new BusinessValidationException("Please choose a document file (PDF, JPEG, or PNG) to upload.");
		}
		if (file.getSize() > MAX_FILE_SIZE_BYTES) {
			throw new BusinessValidationException("Document file size exceeds the 5 MB limit.");
		}
		String declaredMime = file.getContentType();
		if (!StringUtils.hasText(declaredMime) || !ALLOWED_MIME_TYPES.contains(declaredMime.toLowerCase())) {
			throw new BusinessValidationException("Only PDF, JPEG, and PNG supporting documents are allowed.");
		}

		byte[] plaintext;
		try {
			plaintext = file.getBytes();
		} catch (IOException ex) {
			throw new BusinessValidationException("Unable to read uploaded document.");
		}

		String detectedMime = detectValidatedMime(plaintext);
		if (detectedMime == null) {
			throw new BusinessValidationException("Invalid or corrupted document content. Upload a genuine PDF, JPEG, or PNG.");
		}

		if (detectedMime.startsWith("image/")) {
			try {
				BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(plaintext));
				if (decoded == null || decoded.getWidth() < 100 || decoded.getHeight() < 100) {
					throw new BusinessValidationException("Uploaded document image is unreadable or too low resolution.");
				}
			} catch (IOException ex) {
				throw new BusinessValidationException("Uploaded document image appears corrupted.");
			}
		}

		byte[] iv = new byte[GCM_IV_LENGTH];
		secureRandom.nextBytes(iv);
		byte[] ciphertext = encryptAesGcm(plaintext, iv);

		String relativeKey = "scheme-docs/tenant-" + tenantId + "/farmer-" + farmerId
				+ "/" + UUID.randomUUID() + ".enc";
		Path targetPath = uploadRoot.resolve(relativeKey).normalize();
		if (!targetPath.startsWith(uploadRoot)) {
			throw new BusinessValidationException("Invalid private storage path.");
		}
		try {
			Files.createDirectories(targetPath.getParent());
			Files.write(targetPath, ciphertext);
		} catch (IOException ex) {
			throw new BusinessValidationException("Failed to save encrypted document privately.");
		}

		String safeFilename = sanitizeFilename(file.getOriginalFilename(), detectedMime);
		return new StoredDocumentInfo(
				relativeKey,
				safeFilename,
				detectedMime,
				plaintext.length,
				Base64.getEncoder().encodeToString(iv)
		);
	}

	public byte[] loadAndDecrypt(String storageKey, boolean encrypted, String encryptionIvBase64) {
		if (!StringUtils.hasText(storageKey)) {
			throw new ResourceNotFoundException("Document storage reference missing.");
		}
		Path resolved = uploadRoot.resolve(storageKey).normalize();
		if (!resolved.startsWith(uploadRoot) || !Files.exists(resolved)) {
			throw new ResourceNotFoundException("Stored sensitive document was not found.");
		}
		try {
			byte[] raw = Files.readAllBytes(resolved);
			if (!encrypted) {
				return raw;
			}
			if (!StringUtils.hasText(encryptionIvBase64)) {
				throw new BusinessValidationException("Document decryption metadata is missing.");
			}
			byte[] iv = Base64.getDecoder().decode(encryptionIvBase64);
			return decryptAesGcm(raw, iv);
		} catch (IOException ex) {
			throw new ResourceNotFoundException("Unable to read stored document.");
		}
	}

	/**
	 * Stores a validated receipt (PDF/JPEG/PNG) encrypted with AES-256-GCM by prepending
	 * the random 12-byte GCM IV to the ciphertext file under private non-webroot storage.
	 */
	public StoredDocumentInfo validateEncryptAndStoreReceipt(MultipartFile file, Long tenantId, Long farmerId) {
		byte[] plaintext = validateFileAndExtractBytes(file);
		byte[] iv = new byte[GCM_IV_LENGTH];
		secureRandom.nextBytes(iv);
		byte[] ciphertext = encryptAesGcm(plaintext, iv);
		byte[] combined = new byte[iv.length + ciphertext.length];
		System.arraycopy(iv, 0, combined, 0, iv.length);
		System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);

		String relativeKey = "finance-receipts/tenant-" + tenantId + "/farmer-" + farmerId
				+ "/" + UUID.randomUUID() + ".enc";
		Path targetPath = uploadRoot.resolve(relativeKey).normalize();
		if (!targetPath.startsWith(uploadRoot)) {
			throw new BusinessValidationException("Invalid private storage path.");
		}
		try {
			Files.createDirectories(targetPath.getParent());
			Files.write(targetPath, combined);
		} catch (IOException ex) {
			throw new BusinessValidationException("Failed to save encrypted receipt privately.");
		}
		String detectedMime = detectValidatedMime(plaintext);
		return new StoredDocumentInfo(
				relativeKey,
				sanitizeFilename(file.getOriginalFilename(), detectedMime),
				detectedMime,
				plaintext.length,
				null
		);
	}

	public byte[] loadAndDecryptReceipt(String storageKey) {
		if (!StringUtils.hasText(storageKey)) {
			throw new ResourceNotFoundException("Receipt reference not found.");
		}
		Path resolved = uploadRoot.resolve(storageKey).normalize();
		if (!resolved.startsWith(uploadRoot) || !Files.exists(resolved)) {
			throw new ResourceNotFoundException("Stored receipt was not found.");
		}
		try {
			byte[] combined = Files.readAllBytes(resolved);
			if (combined.length <= GCM_IV_LENGTH) {
				throw new BusinessValidationException("Corrupted encrypted receipt data.");
			}
			byte[] iv = new byte[GCM_IV_LENGTH];
			byte[] ciphertext = new byte[combined.length - GCM_IV_LENGTH];
			System.arraycopy(combined, 0, iv, 0, GCM_IV_LENGTH);
			System.arraycopy(combined, GCM_IV_LENGTH, ciphertext, 0, ciphertext.length);
			return decryptAesGcm(ciphertext, iv);
		} catch (IOException ex) {
			throw new ResourceNotFoundException("Unable to read stored receipt.");
		}
	}

	private byte[] validateFileAndExtractBytes(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new BusinessValidationException("Please choose a file (PDF, JPEG, or PNG) to upload.");
		}
		if (file.getSize() > MAX_FILE_SIZE_BYTES) {
			throw new BusinessValidationException("File size exceeds the 5 MB limit.");
		}
		String declaredMime = file.getContentType();
		if (!StringUtils.hasText(declaredMime) || !ALLOWED_MIME_TYPES.contains(declaredMime.toLowerCase())) {
			throw new BusinessValidationException("Only PDF, JPEG, and PNG files are allowed.");
		}
		byte[] plaintext;
		try {
			plaintext = file.getBytes();
		} catch (IOException ex) {
			throw new BusinessValidationException("Unable to read uploaded file.");
		}
		String detectedMime = detectValidatedMime(plaintext);
		if (detectedMime == null) {
			throw new BusinessValidationException("Invalid or corrupted file content. Upload a genuine PDF, JPEG, or PNG.");
		}
		if (detectedMime.startsWith("image/")) {
			try {
				BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(plaintext));
				if (decoded == null || decoded.getWidth() < 100 || decoded.getHeight() < 100) {
					throw new BusinessValidationException("Uploaded image is unreadable or too low resolution.");
				}
			} catch (IOException ex) {
				throw new BusinessValidationException("Uploaded image appears corrupted.");
			}
		}
		return plaintext;
	}

	public void deleteIfExists(String storageKey) {
		if (!StringUtils.hasText(storageKey)) {
			return;
		}
		Path resolved = uploadRoot.resolve(storageKey).normalize();
		if (!resolved.startsWith(uploadRoot)) {
			return;
		}
		try {
			Files.deleteIfExists(resolved);
		} catch (IOException ex) {
			log.warn("Could not delete private document file {}: {}", storageKey, ex.getMessage());
		}
	}

	private byte[] encryptAesGcm(byte[] plaintext, byte[] iv) {
		try {
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.ENCRYPT_MODE, aesKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
			return cipher.doFinal(plaintext);
		} catch (GeneralSecurityException ex) {
			throw new BusinessValidationException("Failed to encrypt sensitive document.");
		}
	}

	private byte[] decryptAesGcm(byte[] ciphertext, byte[] iv) {
		try {
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.DECRYPT_MODE, aesKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
			return cipher.doFinal(ciphertext);
		} catch (GeneralSecurityException ex) {
			throw new BusinessValidationException("Unable to decrypt sensitive document.");
		}
	}

	private String detectValidatedMime(byte[] bytes) {
		if (bytes.length < 8) {
			return null;
		}
		// %PDF-
		if (bytes[0] == 0x25 && bytes[1] == 0x50 && bytes[2] == 0x44 && bytes[3] == 0x46 && bytes[4] == 0x2D) {
			return "application/pdf";
		}
		// JPEG FF D8 FF
		if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
			return "image/jpeg";
		}
		// PNG 89 50 4E 47
		if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47) {
			return "image/png";
		}
		return null;
	}

	private String sanitizeFilename(String originalFilename, String mimeType) {
		String fallbackExt = "application/pdf".equals(mimeType) ? ".pdf" : ("image/png".equals(mimeType) ? ".png" : ".jpg");
		if (!StringUtils.hasText(originalFilename)) {
			return "document" + fallbackExt;
		}
		int slash = Math.max(originalFilename.lastIndexOf('/'), originalFilename.lastIndexOf('\\'));
		String nameOnly = slash >= 0 ? originalFilename.substring(slash + 1) : originalFilename;
		String base = nameOnly.replaceAll("[^a-zA-Z0-9._-]", "_");
		if (base.length() > 120) {
			base = base.substring(0, 120);
		}
		return base.isBlank() ? ("document" + fallbackExt) : base;
	}

	public record StoredDocumentInfo(
			String storageKey,
			String originalFilename,
			String contentType,
			long fileSizeBytes,
			String encryptionIvBase64
	) {
	}
}
