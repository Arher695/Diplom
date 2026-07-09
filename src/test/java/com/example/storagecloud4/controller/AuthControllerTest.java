package com.example.storagecloud4.controller;

import com.example.storagecloud4.model.AuthToken;
import com.example.storagecloud4.repository.AuthTokenRepository;
import com.example.storagecloud4.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class AuthControllerTest {

    private AuthService authService;
    private AuthTokenRepository authTokenRepository;
    private AuthController authController;

    @BeforeEach
    void setUp() {
        authService = mock(AuthService.class);
        authTokenRepository = mock(AuthTokenRepository.class);
        authController = new AuthController(authService, authTokenRepository);
    }

    @Test
    void testLoginSuccessful() {
        // Arrange
        AuthController.LoginRequest request = new AuthController.LoginRequest("user", "password");
        String token = "test-token-123";

        when(authService.login(eq(request))).thenReturn(Optional.of(new AuthController.LoginResponse(token)));

        // Act
        ResponseEntity response = authController.login(request);

        // Assert
        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        verify(authService, times(1)).login(eq(request));
    }

    @Test
    void testLoginInvalidCredentials() {
        // Arrange
        AuthController.LoginRequest request = new AuthController.LoginRequest("user", "wrong");

        when(authService.login(eq(request))).thenReturn(Optional.empty());

        // Act
        ResponseEntity response = authController.login(request);

        // Assert
        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        verify(authService, times(1)).login(eq(request));
    }

    @Test
    void testLogoutSuccessful() {
        // Arrange
        AuthToken token = new AuthToken();
        token.setExpiresAt(LocalDateTime.now().plusHours(1));

        when(authTokenRepository.findByToken("token")).thenReturn(Optional.of(token));

        // Act
        ResponseEntity<Void> response = authController.logout("token");

        // Assert
        assertEquals(200, response.getStatusCode().value());
        verify(authTokenRepository, times(1)).findByToken("token");
        verify(authTokenRepository, times(1)).delete(eq(token));
    }

    @Test
    void testLogoutTokenNotFound() {
        // Arrange
        when(authTokenRepository.findByToken("nonexistent")).thenReturn(Optional.empty());

        // Act
        ResponseEntity<Void> response = authController.logout("nonexistent");

        // Assert
        assertEquals(401, response.getStatusCode().value());
        verify(authTokenRepository, times(1)).findByToken("nonexistent");
        verify(authTokenRepository, never()).delete(any());
    }

    @Test
    void testLogoutTokenExpired() {
        // Arrange
        AuthToken token = new AuthToken();
        token.setExpiresAt(LocalDateTime.now().minusHours(1)); // expired

        when(authTokenRepository.findByToken("expired")).thenReturn(Optional.of(token));

        // Act
        ResponseEntity<Void> response = authController.logout("expired");

        // Assert
        assertEquals(401, response.getStatusCode().value());
        verify(authTokenRepository, times(1)).findByToken("expired");
        verify(authTokenRepository, times(1)).delete(eq(token));
    }

    @Test
    void testLogoutWithBearerPrefix() {
        // Arrange
        AuthToken token = new AuthToken();
        token.setExpiresAt(LocalDateTime.now().plusHours(1));

        when(authTokenRepository.findByToken("token")).thenReturn(Optional.of(token));

        // Act
        ResponseEntity<Void> response = authController.logout("Bearer token");

        // Assert
        assertEquals(200, response.getStatusCode().value());
        verify(authTokenRepository, times(1)).findByToken("token");
    }

    @Test
    void testLoginRequestRecord() {
        // Arrange
        AuthController.LoginRequest request = new AuthController.LoginRequest("user", "pass");

        // Assert
        assertEquals("user", request.login());
        assertEquals("pass", request.password());
    }

    @Test
    void testLoginResponseRecord() {
        // Arrange
        AuthController.LoginResponse response = new AuthController.LoginResponse("token123");

        // Assert
        assertEquals("token123", response.auth_token());
    }
}
