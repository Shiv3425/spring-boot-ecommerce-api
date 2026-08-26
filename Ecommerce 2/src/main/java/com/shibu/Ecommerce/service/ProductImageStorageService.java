package com.shibu.Ecommerce.service;

import com.shibu.Ecommerce.exception.FileStorageException;
import com.shibu.Ecommerce.exception.InvalidProductImageException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class ProductImageStorageService {

    private static final String PUBLIC_URL_PREFIX = "/uploads/products/";
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    private final Path productUploadDirectory;
    private final long maxImageSizeBytes;

    public ProductImageStorageService(
            @Value("${app.upload.product-dir:uploads/products}") String productUploadDirectory,
            @Value("${app.upload.max-image-size-bytes:5242880}") long maxImageSizeBytes) {
        this.productUploadDirectory = Path.of(productUploadDirectory)
                .toAbsolutePath()
                .normalize();
        this.maxImageSizeBytes = maxImageSizeBytes;
        initializeDirectory();
    }

    public String store(MultipartFile image) {
        validate(image);

        String extension = extensionFor(image.getContentType());
        String storedFilename = UUID.randomUUID() + extension;
        Path target = productUploadDirectory.resolve(storedFilename).normalize();

        if (!target.getParent().equals(productUploadDirectory)) {
            throw new InvalidProductImageException("Invalid image filename");
        }

        try (InputStream inputStream = image.getInputStream()) {
            Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
            return PUBLIC_URL_PREFIX + storedFilename;
        } catch (IOException exception) {
            throw new FileStorageException("Could not store product image", exception);
        }
    }

    public void deleteQuietly(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank() || !imageUrl.startsWith(PUBLIC_URL_PREFIX)) {
            return;
        }

        String filename = imageUrl.substring(PUBLIC_URL_PREFIX.length());
        if (filename.isBlank() || filename.contains("/") || filename.contains("\\")) {
            return;
        }

        Path target = productUploadDirectory.resolve(filename).normalize();
        if (!target.getParent().equals(productUploadDirectory)) {
            return;
        }

        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
            // Image cleanup must not make an otherwise valid product transaction fail.
        }
    }

    private void initializeDirectory() {
        try {
            Files.createDirectories(productUploadDirectory);
        } catch (IOException exception) {
            throw new FileStorageException("Could not initialize product image directory", exception);
        }
    }

    private void validate(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new InvalidProductImageException("Product image is required");
        }

        if (image.getSize() > maxImageSizeBytes) {
            throw new InvalidProductImageException("Product image exceeds the 5 MB limit");
        }

        String contentType = image.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new InvalidProductImageException("Only JPEG, PNG, and WEBP product images are allowed");
        }

        validateSignature(image, contentType.toLowerCase(Locale.ROOT));
    }

    private void validateSignature(MultipartFile image, String contentType) {
        byte[] header = new byte[12];
        int read;

        try (InputStream inputStream = image.getInputStream()) {
            read = inputStream.read(header);
        } catch (IOException exception) {
            throw new InvalidProductImageException("Product image could not be read");
        }

        boolean valid = switch (contentType) {
            case "image/jpeg" -> read >= 3
                    && unsigned(header[0]) == 0xFF
                    && unsigned(header[1]) == 0xD8
                    && unsigned(header[2]) == 0xFF;
            case "image/png" -> read >= 8
                    && unsigned(header[0]) == 0x89
                    && unsigned(header[1]) == 0x50
                    && unsigned(header[2]) == 0x4E
                    && unsigned(header[3]) == 0x47
                    && unsigned(header[4]) == 0x0D
                    && unsigned(header[5]) == 0x0A
                    && unsigned(header[6]) == 0x1A
                    && unsigned(header[7]) == 0x0A;
            case "image/webp" -> read >= 12
                    && header[0] == 'R'
                    && header[1] == 'I'
                    && header[2] == 'F'
                    && header[3] == 'F'
                    && header[8] == 'W'
                    && header[9] == 'E'
                    && header[10] == 'B'
                    && header[11] == 'P';
            default -> false;
        };

        if (!valid) {
            throw new InvalidProductImageException("Uploaded file content does not match its image type");
        }
    }

    private int unsigned(byte value) {
        return value & 0xFF;
    }

    private String extensionFor(String contentType) {
        return switch (contentType.toLowerCase(Locale.ROOT)) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> throw new InvalidProductImageException("Unsupported image type");
        };
    }
}
