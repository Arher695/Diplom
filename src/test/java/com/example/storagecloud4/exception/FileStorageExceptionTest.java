package com.example.storagecloud4.exception;

import java.io.IOException;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FileStorageExceptionTest {

    @Test
    void testConstructorWithMessage() {
        // Act
        FileStorageException ex = new FileStorageException("File system error");

        // Assert
        assertEquals("File system error", ex.getMessage());
        assertNull(ex.getCause());
    }

    @Test
    void testConstructorWithMessageAndCause() {
        // Arrange
        IOException cause = new IOException("Disk error");

        // Act
        FileStorageException ex = new FileStorageException("File system error", cause);

        // Assert
        assertEquals("File system error", ex.getMessage());
        assertNotNull(ex.getCause());
        assertEquals("Disk error", ex.getCause().getMessage());
    }
}
