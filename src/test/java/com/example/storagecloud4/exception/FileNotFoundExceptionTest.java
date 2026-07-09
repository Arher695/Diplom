package com.example.storagecloud4.exception;

import java.io.IOException;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FileNotFoundExceptionTest {

    @Test
    void testConstructorWithMessage() {
        // Act
        FileNotFoundException ex = new FileNotFoundException("File not found");

        // Assert
        assertEquals("File not found", ex.getMessage());
        assertNull(ex.getCause());
    }

    @Test
    void testConstructorWithMessageAndCause() {
        // Arrange
        IOException cause = new IOException("Read error");

        // Act
        FileNotFoundException ex = new FileNotFoundException("File not found", cause);

        // Assert
        assertEquals("File not found", ex.getMessage());
        assertNotNull(ex.getCause());
        assertEquals("Read error", ex.getCause().getMessage());
    }
}
