package com.example.storagecloud4.controller;

import com.example.storagecloud4.model.AuthToken;
import com.example.storagecloud4.repository.AuthTokenRepository;
import com.example.storagecloud4.service.AuthService;
import com.example.storagecloud4.util.AppLogger;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("")
public class AuthController {

    private final AuthService authService;
    private final AuthTokenRepository authTokenRepository;

    public AuthController(AuthService authService, AuthTokenRepository authTokenRepository) {
        this.authService = authService;
        this.authTokenRepository = authTokenRepository;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        if (request == null) {
            AppLogger.warn("Login attempt with null request");
            return ResponseEntity.badRequest().body(Map.of("message", "Invalid request", "id", 1));
        }
        
        String login = request.login();
        AppLogger.info("Login attempt for user: {}", login != null ? login : "[null]");
        
        var loginResponse = authService.login(request);
        
        if (loginResponse.isEmpty()) {
            AppLogger.warn("Invalid login attempt for user: {}", login != null ? login : "[null]");
            return ResponseEntity.badRequest().body(Map.of("message", "Invalid credentials", "id", 1));
        }
        
        // Извлечение токена из LoginResponse
        String authToken = loginResponse.get().auth_token();
        
        AppLogger.info("User logged in successfully: {} (token: {})", login, authToken);
        
        // Возвращаем Map для правильного формата auth-token
        return ResponseEntity.ok().body(Map.of("auth-token", authToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("auth-token") String token) {
        AppLogger.info("Logout request for token: {}", token);
        
        // Удаление префикса Bearer если он есть (frontend добавляет Bearer к токену)
        String cleanToken = token.startsWith("Bearer ") ? token.substring(7) : token;
        
        // Проверка валидности токена перед удалением
        Optional<AuthToken> authTokenOpt = authTokenRepository.findByToken(cleanToken);
        if (authTokenOpt.isEmpty()) {
            AppLogger.warn("Logout failed: token not found: {}", cleanToken);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        AuthToken authToken = authTokenOpt.get();
        // Проверяем, не истек ли токен
        if (authToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            authTokenRepository.delete(authToken);
            AppLogger.warn("Logout failed: token expired: {}", cleanToken);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        authTokenRepository.delete(authToken);
        AppLogger.info("User logged out successfully (token: {})", cleanToken);
        return ResponseEntity.ok().build();
    }

    // Record для login-запроса (вместо класса)
    public record LoginRequest(String login, String password) {}

    // Record для login-ответа (вместо класса)
    public record LoginResponse(@com.fasterxml.jackson.annotation.JsonProperty("auth-token") String auth_token) {}

}
