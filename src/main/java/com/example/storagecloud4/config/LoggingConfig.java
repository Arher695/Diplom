package com.example.storagecloud4.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Конфигурация логирования
 */
@Configuration
public class LoggingConfig {

    private static final Logger logger = LoggerFactory.getLogger(LoggingConfig.class);

    /**
     * Логгер приложения
     */
    @Bean
    public Logger applicationLogger() {
        return LoggerFactory.getLogger("com.example.storagecloud4");
    }

    /**
     * Логгер безопасности
     */
    @Bean
    public Logger securityLogger() {
        return LoggerFactory.getLogger("com.example.storagecloud4.security");
    }

    /**
     * Логгер HTTP запросов
     */
    @Bean
    public Logger httpLogger() {
        return LoggerFactory.getLogger("com.example.storagecloud4.http");
    }

    /**
     * Логгер сервисов
     */
    @Bean
    public Logger serviceLogger() {
        return LoggerFactory.getLogger("com.example.storagecloud4.service");
    }
}
