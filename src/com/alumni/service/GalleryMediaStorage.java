package com.alumni.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.Set;

@Service
public class GalleryMediaStorage {
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;
    private static final long MAX_IMAGE_PIXELS = 20_000_000;
    private static final Set<String> SUPPORTED_FORMATS = Set.of("jpeg", "png");

    private final Path uploadDirectory;
    private final SecureRandom random = new SecureRandom();

    public GalleryMediaStorage(
            @Value("${alumni.gallery.upload-dir:uploads/gallery}") String uploadDirectory) {
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    public StoredGalleryMedia store(int memberId, MultipartFile upload) throws IOException {
        if (upload == null || upload.isEmpty()) {
            throw new IllegalArgumentException("Choose an image to upload.");
        }
        if (upload.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("Gallery images must be 5 MB or smaller.");
        }

        BufferedImage image;
        String format;
        try (var uploadStream = upload.getInputStream();
                ImageInputStream input = ImageIO.createImageInputStream(uploadStream)) {
            if (input == null) {
                throw new IllegalArgumentException("The selected file is not a supported image.");
            }
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new IllegalArgumentException("Upload a valid JPEG or PNG image.");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!SUPPORTED_FORMATS.contains(format)) {
                    throw new IllegalArgumentException("Upload a valid JPEG or PNG image.");
                }
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || (long) width * height > MAX_IMAGE_PIXELS) {
                    throw new IllegalArgumentException("The selected image dimensions are too large.");
                }
                image = reader.read(0);
                if (image == null) {
                    throw new IllegalArgumentException("The selected file is not a valid image.");
                }
            } finally {
                reader.dispose();
            }
        }

        String extension = format.equals("jpeg") ? ".jpg" : ".png";
        String fileName = memberId + "-" + Long.toUnsignedString(random.nextLong(), 36) + extension;
        Files.createDirectories(uploadDirectory);
        Path destination = uploadDirectory.resolve(fileName).normalize();
        if (!destination.getParent().equals(uploadDirectory)) {
            throw new IOException("Invalid gallery image path.");
        }
        if (!ImageIO.write(image, format.equals("jpeg") ? "jpg" : "png", destination.toFile())) {
            throw new IOException("No image encoder is available for the gallery upload.");
        }

        String publicPath = "/uploads/gallery/" + fileName;
        if (publicPath.length() > 45) {
            Files.deleteIfExists(destination);
            throw new IOException("Generated gallery image path exceeds the database limit.");
        }
        return new StoredGalleryMedia(publicPath, destination);
    }

    public void delete(StoredGalleryMedia media) throws IOException {
        if (media != null) {
            Files.deleteIfExists(media.file());
        }
    }

    public record StoredGalleryMedia(String publicPath, Path file) {
    }
}
