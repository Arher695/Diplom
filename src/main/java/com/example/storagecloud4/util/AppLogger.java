package com.example.storagecloud4.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.Map;


public class AppLogger {

    private static final Logger logger = LoggerFactory.getLogger(AppLogger.class);

    public enum LogLevel {
        DEBUG("DEBUG", 1),
        INFO("INFO", 2),
        WARN("WARN", 3),
        ERROR("ERROR", 4);

        private final String level;
        private final int priority;

        LogLevel(String level, int priority) {
            this.level = level;
            this.priority = priority;
        }

        public String getLevel() {
            return level;
        }

        public int getPriority() {
            return priority;
        }
    }

    private static LogLevel currentLevel = LogLevel.DEBUG;


    public static void setLevel(LogLevel level) {
        currentLevel = level;
    }


    public static LogLevel getLevel() {
        return currentLevel;
    }


    private static boolean shouldLog(LogLevel level) {
        return level.getPriority() >= currentLevel.getPriority();
    }


    // Получение информации о методе, вызвавшем лог

    private static String getCallerInfo() {
        StackTraceElement[] stackTrace = new RuntimeException().getStackTrace();
        for (StackTraceElement element : stackTrace) {
            String className = element.getClassName();

            // Пропускаем классы из логера и утилит

            if (!className.startsWith("com.example.storagecloud4.util.") &&
                    !className.startsWith("org.slf4j.")) {
                return className.substring(className.lastIndexOf('.') + 1) + "." + element.getMethodName();
            }
        }
        return "Unknown";
    }

    public static void debug(String message, Object... args) {
        if (shouldLog(LogLevel.DEBUG)) {
            String formattedMessage = String.format(message, args);
            String caller = getCallerInfo();
            logger.debug("[{}] [{}] {}", LocalDateTime.now().toString(), caller, formattedMessage);
        }
    }


    public static void info(String message, Object... args) {
        if (shouldLog(LogLevel.INFO)) {
            String formattedMessage = String.format(message, args);
            String caller = getCallerInfo();
            logger.info("[{}] [{}] {}", LocalDateTime.now().toString(), caller, formattedMessage);
        }
    }

    public static void warn(String message, Object... args) {
        if (shouldLog(LogLevel.WARN)) {
            String formattedMessage = String.format(message, args);
            String caller = getCallerInfo();
            logger.warn("[{}] [{}] {}", LocalDateTime.now().toString(), caller, formattedMessage);
        }
    }


    public static void error(String message, Object... args) {
        if (shouldLog(LogLevel.ERROR)) {
            String formattedMessage = String.format(message, args);
            String caller = getCallerInfo();
            logger.error("[{}] [{}] {}", LocalDateTime.now().toString(), caller, formattedMessage);
        }
    }


    public static void error(Exception e, String message, Object... args) {
        if (shouldLog(LogLevel.ERROR)) {
            String formattedMessage = String.format(message, args);
            String caller = getCallerInfo();
            logger.error("[{}] [{}] {}", LocalDateTime.now().toString(), caller, formattedMessage, e);
        }
    }

    public static void infoWithMetadata(String message, Map<String, Object> metadata, Object... args) {
        if (shouldLog(LogLevel.INFO)) {
            String formattedMessage = String.format(message, args);
            String caller = getCallerInfo();
            logger.info("[{}] [{}] {} Metadata: {}", LocalDateTime.now().toString(), caller, formattedMessage, metadata);
        }
    }


    public static void logHttpRequest(String method, String url, Map<String, String> headers, Object body) {
        if (shouldLog(LogLevel.DEBUG)) {
            logger.debug("[{}] [HTTP REQUEST] {} {} Headers: {} Body: {}",
                    LocalDateTime.now().toString(), method, url, headers, body);
        }
    }


    public static void logHttpResponse(String method, String url, int statusCode, Map<String, String> headers, Object body) {
        if (shouldLog(LogLevel.DEBUG)) {
            logger.debug("[{}] [HTTP RESPONSE] {} {} Status: {} Headers: {} Body: {}",
                    LocalDateTime.now().toString(), method, url, statusCode, headers, body);
        }
    }
}
