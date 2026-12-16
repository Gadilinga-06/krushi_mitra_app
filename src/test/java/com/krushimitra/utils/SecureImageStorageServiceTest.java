package com.krushimitra.utils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import com.krushimitra.config.AppProperties;

class SecureImageStorageServiceTest {

	@TempDir
	Path persistentUploadDir;

	@Test
	void uploadedCropImageRemainsReadableAcrossServiceRestartWhenUploadDirPersists() throws Exception {
		BufferedImage image = new BufferedImage(160, 160, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		ImageIO.write(image, "png", baos);
		byte[] pngBytes = baos.toByteArray();

		AppProperties props = new AppProperties();
		props.getStorage().setUploadDir(persistentUploadDir.toString());
		SecureImageStorageService beforeRestart = new SecureImageStorageService(props);

		MockMultipartFile multipart = new MockMultipartFile("image", "leaf.png", "image/png", pngBytes);
		var stored = beforeRestart.validateAndStore(multipart, 1L, 10L);
		assertTrue(Files.exists(persistentUploadDir.resolve(stored.relativeKey())));

		// Simulate container redeployment mounting the same /app/uploads persistent volume
		AppProperties restartedProps = new AppProperties();
		restartedProps.getStorage().setUploadDir(persistentUploadDir.toString());
		SecureImageStorageService afterRestart = new SecureImageStorageService(restartedProps);

		byte[] loaded = afterRestart.loadImageBytes(stored.relativeKey());
		assertArrayEquals(pngBytes, loaded);
	}
}
