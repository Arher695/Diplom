package com.example.storagecloud4.exception;

import java.io.IOException;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FileAccessDeniedExceptionTest {

    @Test
    void testConstructorWithMessage() {
        // Act
        FileAccessDeniedException ex = new FileAccessDeniedException("Unauthorized");

        // Assert
        assertEquals("Unauthorized", ex.getMessage());
        assertNull(ex.getCause());
    }

    @Test
    void testConstructorWithMessageAndCause() {
        // Arrange
        RuntimeException cause = new RuntimeException("Token expired");

        // Act
        FileAccessDeniedException ex = new FileAccessDeniedException("Unauthorized", cause);

        // Assert
        assertEquals("Unauthorized", ex.getMessage());
        assertNotNull(ex.getCause());
        assertEquals("Token expired", ex.getCause().getMessage());
    }
}
