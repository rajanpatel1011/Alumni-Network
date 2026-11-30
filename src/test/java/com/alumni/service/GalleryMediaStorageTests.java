package com.alumni.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GalleryMediaStorageTests {
    @TempDir
    Path uploadDirectory;

    @Test
    void deletesOnlyManagedGalleryPaths() throws Exception {
        GalleryMediaStorage storage = new GalleryMediaStorage(uploadDirectory.toString());
        Path managedFile = Files.writeString(uploadDirectory.resolve("7-photo.png"), "image");
        Path legacyFile = Files.writeString(uploadDirectory.resolve("legacy-photo.png"), "image");

        assertTrue(storage.deleteIfManaged("/uploads/gallery/7-photo.png"));
        assertFalse(Files.exists(managedFile));
        assertFalse(storage.deleteIfManaged("/legacy/gallery/legacy-photo.png"));
        assertTrue(Files.exists(legacyFile));
    }

    @Test
    void rejectsTraversalInManagedGalleryPath() {
        GalleryMediaStorage storage = new GalleryMediaStorage(uploadDirectory.toString());

        assertThrows(IOException.class,
                () -> storage.deleteIfManaged("/uploads/gallery/../outside.png"));
    }
}
