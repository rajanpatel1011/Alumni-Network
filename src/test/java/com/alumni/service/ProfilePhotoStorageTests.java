package com.alumni.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

class ProfilePhotoStorageTests {
	@TempDir
	Path temporaryDirectory;

	@Test
	void storesValidatedImageAndCreatesPublicPathWithinColumnLimit() throws Exception {
		ByteArrayOutputStream encoded = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB), "png", encoded);
		MockMultipartFile upload = new MockMultipartFile(
				"profilePhoto", "avatar.dat", "application/octet-stream", encoded.toByteArray());
		ProfilePhotoStorage storage = new ProfilePhotoStorage(temporaryDirectory.toString());

		ProfilePhotoStorage.StoredProfilePhoto stored = storage.store(201402, upload);

		assertTrue(stored.publicPath().startsWith("/uploads/profile/201402-"));
		assertTrue(stored.publicPath().endsWith(".png"));
		assertTrue(stored.publicPath().length() <= 50);
		assertTrue(Files.isRegularFile(stored.file()));
		assertEquals(4, ImageIO.read(stored.file().toFile()).getWidth());
	}

	@Test
	void rejectsNonImageDataEvenWhenFilenameLooksLikeJpeg() {
		MockMultipartFile upload = new MockMultipartFile(
				"profilePhoto", "avatar.jpg", "image/jpeg", "not an image".getBytes());
		ProfilePhotoStorage storage = new ProfilePhotoStorage(temporaryDirectory.toString());

		assertThrows(IllegalArgumentException.class, () -> storage.store(7, upload));
	}
}
