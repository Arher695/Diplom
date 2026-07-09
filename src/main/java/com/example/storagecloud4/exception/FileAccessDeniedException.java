package com.example.storagecloud4.exception;

/**
 * Исключение выбрасывается, когда пользователь не имеет доступа к запрашиваемому ресурсу.
 * Используется при невалидном или истёкшем токене аутентификации.
 */
public class FileAccessDeniedException extends StorageException {
    
    public FileAccessDeniedException(String message) {
        super(message);
    }
    
    public FileAccessDeniedException(String message, Throwable cause) {
        super(message, cause);
    }
}
