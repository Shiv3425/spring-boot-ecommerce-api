package com.shibu.Ecommerce;

import com.shibu.Ecommerce.exception.InvalidProductImageException;
import com.shibu.Ecommerce.service.ProductImageStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductImageStorageServiceTests {

    @TempDir
    Path tempDirectory;

    @Test
    void storesAndDeletesValidPngImage() {
        ProductImageStorageService service = new ProductImageStorageService(
                tempDirectory.toString(),
                5 * 1024 * 1024
        );

        byte[] pngHeader = new byte[]{
                (byte) 0x89, 0x50, 0x4E, 0x47,
                0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x00
        };

        MockMultipartFile image = new MockMultipartFile(
                "image",
                "product.png",
                "image/png",
                pngHeader
        );

        String imageUrl = service.store(image);
        String filename = imageUrl.substring(imageUrl.lastIndexOf('/') + 1);
        Path storedFile = tempDirectory.resolve(filename);

        assertTrue(imageUrl.startsWith("/uploads/products/"));
        assertTrue(Files.exists(storedFile));

        service.deleteQuietly(imageUrl);
        assertFalse(Files.exists(storedFile));
    }

    @Test
    void rejectsFileWhoseContentDoesNotMatchDeclaredImageType() {
        ProductImageStorageService service = new ProductImageStorageService(
                tempDirectory.toString(),
                5 * 1024 * 1024
        );

        MockMultipartFile fakeImage = new MockMultipartFile(
                "image",
                "fake.jpg",
                "image/jpeg",
                "this is not a jpeg".getBytes()
        );

        assertThrows(
                InvalidProductImageException.class,
                () -> service.store(fakeImage)
        );
    }
}
