package com.example.storagecloud4.exception;

import java.io.IOException;

/**
 * Исключение для ситуаций, когда операция в файловой системе или БД не может быть выполнена атомарно.
 * Может быть использовано для инициации процесса восстановления.
 */
public class TransactionException extends RuntimeException {
    
    public TransactionException(String message) {
        super(message);
    }
    
    public TransactionException(String message, Throwable cause) {
        super(message, cause);
    }
    
    /**
     * Проверяет, является ли ошибка временной (можно попробовать повторить).
     */
    public boolean isTransient() {
        return getCause() != null && (
            getCause() instanceof IOException
        );
    }
}
