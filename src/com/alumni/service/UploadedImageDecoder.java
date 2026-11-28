package com.alumni.service;

import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;

final class UploadedImageDecoder {
    private static final long MAX_IMAGE_PIXELS = 20_000_000;
    private static final Set<String> SUPPORTED_FORMATS = Set.of("jpeg", "png");

    private UploadedImageDecoder() {
    }

    static DecodedImage decode(MultipartFile upload) throws IOException {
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
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!SUPPORTED_FORMATS.contains(format)) {
                    throw new IllegalArgumentException("Upload a valid JPEG or PNG image.");
                }
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || (long) width * height > MAX_IMAGE_PIXELS) {
                    throw new IllegalArgumentException("The selected image dimensions are too large.");
                }
                BufferedImage image = reader.read(0);
                if (image == null) {
                    throw new IllegalArgumentException("The selected file is not a valid image.");
                }
                return new DecodedImage(image, format);
            } finally {
                reader.dispose();
            }
        }
    }

    record DecodedImage(BufferedImage image, String format) {
    }
}
