package com.example.storagecloud4.exception;

import java.io.IOException;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StorageExceptionTest {

    @Test
    void testConstructorWithMessage() {
        // Act
        StorageException ex = new StorageException("Storage error");

        // Assert
        assertEquals("Storage error", ex.getMessage());
        assertNull(ex.getCause());
    }

    @Test
    void testConstructorWithMessageAndCause() {
        // Arrange
        IOException cause = new IOException("Storage error");

        // Act
        StorageException ex = new StorageException("Storage error", cause);

        // Assert
        assertEquals("Storage error", ex.getMessage());
        assertNotNull(ex.getCause());
        assertEquals("Storage error", ex.getCause().getMessage());
    }
}
