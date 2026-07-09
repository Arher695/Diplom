package com.example.storagecloud4.exception;

import java.io.IOException;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TransactionExceptionTest {

    @Test
    void testConstructorWithMessage() {
        // Act
        TransactionException ex = new TransactionException("Test message");

        // Assert
        assertEquals("Test message", ex.getMessage());
        assertNull(ex.getCause());
    }

    @Test
    void testConstructorWithMessageAndCause() {
        // Arrange
        IOException cause = new IOException("Original error");

        // Act
        TransactionException ex = new TransactionException("Test message", cause);

        // Assert
        assertEquals("Test message", ex.getMessage());
        assertNotNull(ex.getCause());
        assertEquals("Original error", ex.getCause().getMessage());
    }

    @Test
    void testIsTransientWithIOException() {
        // Arrange
        IOException cause = new IOException("File not found");
        TransactionException ex = new TransactionException("Transaction failed", cause);

        // Act
        boolean isTransient = ex.isTransient();

        // Assert
        assertTrue(isTransient);
    }

    @Test
    void testIsTransientWithRuntimeException() {
        // Arrange
        RuntimeException cause = new RuntimeException("Some error");
        TransactionException ex = new TransactionException("Transaction failed", cause);

        // Act
        boolean isTransient = ex.isTransient();

        // Assert
        assertFalse(isTransient);
    }

    @Test
    void testIsTransientWithoutCause() {
        // Arrange
        TransactionException ex = new TransactionException("Transaction failed");

        // Act
        boolean isTransient = ex.isTransient();

        // Assert
        assertFalse(isTransient);
    }
}
