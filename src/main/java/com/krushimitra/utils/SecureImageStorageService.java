package com.krushimitra.utils;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.krushimitra.config.AppProperties;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;

/**
 * Validates crop photographs (magic bytes, MIME, dimensions, size) and stores them
 * in a private, non-webroot directory with path-traversal protection.
 */
@Service
public class SecureImageStorageService {

	private static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L;
	private static final int MIN_DIMENSION_PX = 128;
	private static final int MAX_DIMENSION_PX = 8000;
	private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/jpg", "image/png");

	private final Path uploadRoot;

	public SecureImageStorageService(AppProperties appProperties) {
		this.uploadRoot = Path.of(appProperties.getStorage().getUploadDir()).toAbsolutePath().normalize();
	}

	public StoredImageInfo validateAndStore(MultipartFile file, Long tenantId, Long farmerId) {
		if (file == null || file.isEmpty()) {
			throw new BusinessValidationException("Please select or capture a crop photograph to analyze.");
		}
		if (file.getSize() > MAX_FILE_SIZE_BYTES) {
			throw new BusinessValidationException("Image size exceeds the 5 MB limit.");
		}
		String contentType = file.getContentType();
		if (!StringUtils.hasText(contentType) || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
			throw new BusinessValidationException("Only JPEG and PNG crop images are supported.");
		}

		byte[] bytes;
		try {
			bytes = file.getBytes();
		} catch (IOException ex) {
			throw new BusinessValidationException("Unable to read uploaded image.");
		}

		String detectedFormat = detectMagicFormat(bytes);
		if (detectedFormat == null) {
			throw new BusinessValidationException("Invalid image file content. Upload a genuine JPEG or PNG photo.");
		}

		BufferedImage decoded;
		try {
			decoded = ImageIO.read(new ByteArrayInputStream(bytes));
		} catch (IOException ex) {
			throw new BusinessValidationException("Uploaded image appears corrupted.");
		}
		if (decoded == null) {
			throw new BusinessValidationException("Unable to decode image content. Upload a valid JPEG or PNG file.");
		}
		if (decoded.getWidth() < MIN_DIMENSION_PX || decoded.getHeight() < MIN_DIMENSION_PX) {
			throw new BusinessValidationException(
					"Image resolution is too small (minimum 128x128 px required for crop analysis).");
		}
		if (decoded.getWidth() > MAX_DIMENSION_PX || decoded.getHeight() > MAX_DIMENSION_PX) {
			throw new BusinessValidationException("Image dimensions exceed maximum supported size (8000x8000 px).");
		}

		String relativeKey = "disease-images/tenant-" + tenantId + "/farmer-" + farmerId
				+ "/" + UUID.randomUUID() + "." + detectedFormat;
		Path targetPath = uploadRoot.resolve(relativeKey).normalize();
		if (!targetPath.startsWith(uploadRoot)) {
			throw new BusinessValidationException("Invalid storage path.");
		}
		try {
			Files.createDirectories(targetPath.getParent());
			Files.write(targetPath, bytes);
		} catch (IOException ex) {
			throw new BusinessValidationException("Failed to store uploaded crop image safely.");
		}

		return new StoredImageInfo(
				relativeKey,
				"jpg".equals(detectedFormat) ? "image/jpeg" : "image/png",
				decoded.getWidth(),
				decoded.getHeight(),
				bytes
		);
	}

	public byte[] loadImageBytes(String relativeKey) {
		if (!StringUtils.hasText(relativeKey)) {
			throw new ResourceNotFoundException("Image reference not found.");
		}
		Path resolved = uploadRoot.resolve(relativeKey).normalize();
		if (!resolved.startsWith(uploadRoot) || !Files.exists(resolved)) {
			throw new ResourceNotFoundException("Stored crop image not found.");
		}
		try {
			return Files.readAllBytes(resolved);
		} catch (IOException ex) {
			throw new ResourceNotFoundException("Unable to load stored crop image.");
		}
	}

	public String detectContentType(String relativeKey) {
		return relativeKey != null && relativeKey.toLowerCase().endsWith(".png") ? "image/png" : "image/jpeg";
	}

	private String detectMagicFormat(byte[] bytes) {
		if (bytes.length < 8) {
			return null;
		}
		if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
			return "jpg";
		}
		if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47) {
			return "png";
		}
		return null;
	}

	public record StoredImageInfo(
			String relativeKey,
			String mimeType,
			int width,
			int height,
			byte[] bytes
	) {
	}
}
