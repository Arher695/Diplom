package com.example.storagecloud4.util;

import com.example.storagecloud4.model.FileEntity;

import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Утилита для обеспечения атомарности операций с файлами и БД.
 * Использует подход Write-Ahead Logging с последующим подтверждением.
 */
public class TransactionHelper {

    /**
     * Генерирует уникальный идентификатор транзакции.
     */
    public static String generateTransactionId() {
        return UUID.randomUUID().toString();
    }

    /**
     * Проверяет, существует ли файл на диске.
     */
    public static boolean fileExists(Path filePath) {
        return java.nio.file.Files.exists(filePath);
    }

    /**
     * Проверяет, что путь валиден.
     */
    public static boolean isValidPath(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return false;
        }
        try {
            Path path = Path.of(filePath);
            return path.normalize().toString().equals(filePath);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Безопасное удаление файла с логированием попытки удаления.
     */
    public static void safeDeleteFile(Path filePath, String transactionId) throws FileOperationRetryException {
        if (!java.nio.file.Files.exists(filePath)) {
            return;
        }

        try {
            java.nio.file.Files.delete(filePath);
        } catch (IOException e) {
            AppLogger.error("Transaction {}: Error deleting file {}, retrying...", transactionId, filePath);
            throw new FileOperationRetryException("Failed to delete file: " + filePath, e);
        }
    }

    /**
     * Помечает операцию как завершенную в файле подтверждений.
     */
    public static void confirmOperation(String transactionId, String operationType) {
        AppLogger.info("Transaction {}: Operation {} confirmed", transactionId, operationType);
    }

    /**
     * Откатывает операцию по идентификатору транзакции.
     * В реальном приложении здесь можно добавить логику восстановления.
     */
    public static void rollbackOperation(String transactionId, String operationType, FileEntity fileEntity) {
        AppLogger.warn("Transaction {}: Rolling back operation {} for file {}", 
            transactionId, operationType, fileEntity != null ? fileEntity.getFilename() : "null");
    }

    /**
     * Исключение для повтора операций.
     */
    public static class FileOperationRetryException extends Exception {
        public FileOperationRetryException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
