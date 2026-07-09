package com.example.storagecloud4.exception;

/**
 * Исключение выбрасывается, когда запрашиваемый файл не найден в системе.
 */
public class FileNotFoundException extends StorageException {
    
    public FileNotFoundException(String message) {
        super(message);
    }
    
    public FileNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
