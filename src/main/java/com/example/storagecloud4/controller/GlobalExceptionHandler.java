package com.example.storagecloud4.controller;

import com.example.storagecloud4.exception.FileNotFoundException;
import com.example.storagecloud4.exception.FileStorageException;
import com.example.storagecloud4.exception.FileAccessDeniedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.Map;

/**
 * Глобальный обработчик исключений для облачного хранилища файлов.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(FileNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleFileNotFoundException(FileNotFoundException ex) {
        String message = ex.getMessage() != null ? ex.getMessage() : "File not found";
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(Map.of("message", message, "id", 404));
    }

    @ExceptionHandler(FileStorageException.class)
    public ResponseEntity<Map<String, Object>> handleFileStorageException(FileStorageException ex) {
        String message = ex.getMessage() != null ? ex.getMessage() : "Error working with file system";
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(Map.of("message", message, "id", 500));
    }

    @ExceptionHandler(FileAccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleFileAccessDeniedException(FileAccessDeniedException ex) {
        String message = ex.getMessage() != null ? ex.getMessage() : "Unauthorized";
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(Map.of("message", message, "id", 401));
    }
}
