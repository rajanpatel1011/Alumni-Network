package com.alumni.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;

@Service
public class GalleryMediaStorage {
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;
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

        UploadedImageDecoder.DecodedImage decoded = UploadedImageDecoder.decode(upload);
        String format = decoded.format();

        String extension = format.equals("jpeg") ? ".jpg" : ".png";
        String fileName = memberId + "-" + Long.toUnsignedString(random.nextLong(), 36) + extension;
        Files.createDirectories(uploadDirectory);
        Path destination = uploadDirectory.resolve(fileName).normalize();
        if (!destination.getParent().equals(uploadDirectory)) {
            throw new IOException("Invalid gallery image path.");
        }
        if (!ImageIO.write(decoded.image(), format.equals("jpeg") ? "jpg" : "png", destination.toFile())) {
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

    public boolean deleteIfManaged(String publicPath) throws IOException {
        String prefix = "/uploads/gallery/";
        if (publicPath == null || !publicPath.startsWith(prefix)) {
            return false;
        }

        String fileName = publicPath.substring(prefix.length());
        if (fileName.isBlank() || fileName.contains("/") || fileName.contains("\\")) {
            throw new IOException("Invalid gallery media path.");
        }

        Path file = uploadDirectory.resolve(fileName).normalize();
        if (!file.getParent().equals(uploadDirectory)) {
            throw new IOException("Invalid gallery media path.");
        }
        return Files.deleteIfExists(file);
    }

    public record StoredGalleryMedia(String publicPath, Path file) {
    }
}
