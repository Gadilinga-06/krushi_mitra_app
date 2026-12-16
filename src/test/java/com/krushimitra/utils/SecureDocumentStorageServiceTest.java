package com.krushimitra.utils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockMultipartFile;

import com.krushimitra.config.AppProperties;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;

class SecureDocumentStorageServiceTest {

	@TempDir
	Path tempDir;

	private SecureDocumentStorageService storageService;

	@BeforeEach
	void setUp() {
		AppProperties props = new AppProperties();
		props.getStorage().setUploadDir(tempDir.toString());
		props.getStorage().setDocumentEncryptionKey("test-secret-key-for-aes-gcm-256");
		storageService = new SecureDocumentStorageService(props);
	}

	@Test
	void encryptsPdfAtRestDecryptsCleanlyAndDeletesFromDisk() throws Exception {
		byte[] pdfBytes = "%PDF-1.4\n1 0 obj\n<< /Type /Catalog >>\nendobj\n%%EOF"
				.getBytes(StandardCharsets.US_ASCII);
		MockMultipartFile file = new MockMultipartFile("file", "../rtc_pahani?.pdf", "application/pdf", pdfBytes);

		var stored = storageService.validateEncryptAndStore(file, 1L, 10L);

		assertTrue(stored.storageKey().startsWith("scheme-docs/tenant-1/farmer-10/"));
		assertTrue(stored.storageKey().endsWith(".enc"));
		assertNotNull(stored.encryptionIvBase64());
		assertFalse(stored.originalFilename().contains(".."));

		Path diskFile = tempDir.resolve(stored.storageKey());
		byte[] rawOnDisk = Files.readAllBytes(diskFile);
		assertFalse(Arrays.equals(pdfBytes, rawOnDisk), "Stored document must be encrypted on disk");

		byte[] decrypted = storageService.loadAndDecrypt(stored.storageKey(), true, stored.encryptionIvBase64());
		assertArrayEquals(pdfBytes, decrypted);

		storageService.deleteIfExists(stored.storageKey());
		assertFalse(Files.exists(diskFile));
	}

	@Test
	void rejectsFakePdfHtmlAndOversizedUploadsAndBlocksTraversal() {
		MockMultipartFile disguised = new MockMultipartFile(
				"file", "aadhaar.pdf", "application/pdf",
				"<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8));
		assertThrows(BusinessValidationException.class,
				() -> storageService.validateEncryptAndStore(disguised, 1L, 10L));

		byte[] tooLarge = new byte[(5 * 1024 * 1024) + 64];
		MockMultipartFile huge = new MockMultipartFile("file", "big.pdf", "application/pdf", tooLarge);
		assertThrows(BusinessValidationException.class,
				() -> storageService.validateEncryptAndStore(huge, 1L, 10L));

		assertThrows(ResourceNotFoundException.class,
				() -> storageService.loadAndDecrypt("../../application.properties", false, null));
	}

	@Test
	void decryptsAcrossRestartWithConfiguredKeyAndFailsFastInProdWhenMissing() throws Exception {
		BufferedImage image = new BufferedImage(120, 120, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		ImageIO.write(image, "png", baos);
		byte[] pngBytes = baos.toByteArray();
		MockMultipartFile file = new MockMultipartFile("file", "bill.png", "image/png", pngBytes);

		var stored = storageService.validateEncryptAndStore(file, 1L, 10L);

		AppProperties restartedProps = new AppProperties();
		restartedProps.getStorage().setUploadDir(tempDir.toString());
		restartedProps.getStorage().setDocumentEncryptionKey("test-secret-key-for-aes-gcm-256");
		SecureDocumentStorageService restartedService = new SecureDocumentStorageService(
				restartedProps, new MockEnvironment().withProperty("spring.profiles.active", "prod"));

		byte[] decryptedAfterRestart = restartedService.loadAndDecrypt(
				stored.storageKey(), true, stored.encryptionIvBase64());
		assertArrayEquals(pngBytes, decryptedAfterRestart);

		AppProperties missingKeyProps = new AppProperties();
		missingKeyProps.getStorage().setUploadDir(tempDir.toString());
		MockEnvironment prodEnv = new MockEnvironment().withProperty("spring.profiles.active", "prod");
		assertThrows(IllegalStateException.class,
				() -> new SecureDocumentStorageService(missingKeyProps, prodEnv));
	}
}
