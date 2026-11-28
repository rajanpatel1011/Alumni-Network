package com.alumni.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;

@Service
public class EventMediaStorage {
    private static final String PUBLIC_PATH_PREFIX = "/uploads/events/";
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;
    private final Path uploadDirectory;
    private final SecureRandom random = new SecureRandom();

    public EventMediaStorage(@Value("${alumni.event.upload-dir:uploads/events}") String uploadDirectory) {
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    public StoredEventMedia store(MultipartFile upload) throws IOException {
        if (upload == null || upload.isEmpty()) {
            throw new IllegalArgumentException("Choose an event poster to upload.");
        }
        if (upload.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("Event posters must be 5 MB or smaller.");
        }

        UploadedImageDecoder.DecodedImage decoded = UploadedImageDecoder.decode(upload);
        String format = decoded.format();

        String extension = format.equals("jpeg") ? ".jpg" : ".png";
        String fileName = "e" + Long.toUnsignedString(random.nextLong(), 36) + extension;
        Files.createDirectories(uploadDirectory);
        Path destination = uploadDirectory.resolve(fileName).normalize();
        if (!destination.getParent().equals(uploadDirectory)) {
            throw new IOException("Invalid event poster path.");
        }
        if (!javax.imageio.ImageIO.write(decoded.image(), format.equals("jpeg") ? "jpg" : "png",
                destination.toFile())) {
            throw new IOException("No image encoder is available for the event poster.");
        }

        String publicPath = PUBLIC_PATH_PREFIX + fileName;
        if (publicPath.length() > 50) {
            Files.deleteIfExists(destination);
            throw new IOException("Generated event poster path exceeds the database limit.");
        }
        return new StoredEventMedia(publicPath, destination);
    }

    public void delete(StoredEventMedia media) throws IOException {
        if (media != null) {
            Files.deleteIfExists(media.file());
        }
    }

    public void deleteByPublicPath(String publicPath) throws IOException {
        if (publicPath == null || !publicPath.startsWith(PUBLIC_PATH_PREFIX)) {
            return;
        }
        String fileName = publicPath.substring(PUBLIC_PATH_PREFIX.length());
        if (fileName.isBlank() || fileName.contains("/") || fileName.contains("\\")) {
            return;
        }
        Path file = uploadDirectory.resolve(fileName).normalize();
        if (file.getParent().equals(uploadDirectory)) {
            Files.deleteIfExists(file);
        }
    }

    public record StoredEventMedia(String publicPath, Path file) {
    }
}
