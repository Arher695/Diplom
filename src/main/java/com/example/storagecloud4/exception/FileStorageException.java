package com.example.storagecloud4.exception;

/**
 * Исключение выбрасывается при ошибках работы с файловой системой:
 * - ошибка чтения файла
 * - ошибка записи файла
 * - ошибка удаления файла
 * - ошибка переименования файла
 */
public class FileStorageException extends StorageException {
    
    public FileStorageException(String message) {
        super(message);
    }
    
    public FileStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
