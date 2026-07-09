package com.example.storagecloud4.service;

import com.example.storagecloud4.controller.AuthController;
import com.example.storagecloud4.model.AuthToken;
import com.example.storagecloud4.model.User;
import com.example.storagecloud4.repository.AuthTokenRepository;
import com.example.storagecloud4.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private UserRepository userRepository;
    private AuthTokenRepository authTokenRepository;
    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        authTokenRepository = mock(AuthTokenRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        authService = new AuthService(userRepository, authTokenRepository, passwordEncoder);
    }

    @Test
    void testLoginSuccessful() {
        // Arrange
        AuthController.LoginRequest request = new AuthController.LoginRequest("user", "password");

        User user = new User();
        user.setLogin("user");
        user.setPasswordHash("$2a$10$...");

        when(userRepository.findByLogin("user")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "$2a$10$...")).thenReturn(true);
        when(authTokenRepository.save(any(AuthToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Optional<AuthController.LoginResponse> result = authService.login(request);

        // Assert
        assertTrue(result.isPresent());
        assertNotNull(result.get().auth_token());
        verify(authTokenRepository, times(1)).save(any(AuthToken.class));
    }

    @Test
    void testLoginInvalidCredentials() {
        // Arrange
        AuthController.LoginRequest request = new AuthController.LoginRequest("user", "wrong");

        when(userRepository.findByLogin("user")).thenReturn(Optional.empty());

        // Act
        Optional<AuthController.LoginResponse> result = authService.login(request);

        // Assert
        assertFalse(result.isPresent());
        verify(authTokenRepository, never()).save(any(AuthToken.class));
    }

    @Test
    void testLogout() {
        // Act
        authService.logout("token");

        // Assert
        verify(authTokenRepository, times(1)).deleteByToken("token");
    }

    @Test
    void testGetUserByToken_Success() {
        // Arrange
        AuthToken token = new AuthToken();
        User user = new User();
        token.setUser(user);
        token.setExpiresAt(LocalDateTime.now().plusHours(1));

        when(authTokenRepository.findByToken("token")).thenReturn(Optional.of(token));

        // Act
        Optional<User> result = authService.getUserByToken("token");

        // Assert
        assertTrue(result.isPresent());
        assertEquals(user, result.get());
        verify(authTokenRepository, times(1)).findByToken("token");
    }

    @Test
    void testGetUserByToken_TokenNotFound() {
        // Arrange
        when(authTokenRepository.findByToken("nonexistent")).thenReturn(Optional.empty());

        // Act
        Optional<User> result = authService.getUserByToken("nonexistent");

        // Assert
        assertFalse(result.isPresent());
        verify(authTokenRepository, times(1)).findByToken("nonexistent");
    }

    @Test
    void testGetUserByToken_TokenExpired() {
        // Arrange
        AuthToken token = new AuthToken();
        User user = new User();
        token.setUser(user);
        token.setExpiresAt(LocalDateTime.now().minusHours(1)); // expired

        when(authTokenRepository.findByToken("expired")).thenReturn(Optional.of(token));

        // Act
        Optional<User> result = authService.getUserByToken("expired");

        // Assert
        assertFalse(result.isPresent());
        verify(authTokenRepository, times(1)).findByToken("expired");
    }

    @Test
    void testGetUserByToken_TokenWithNullUser() {
        // Arrange
        AuthToken token = new AuthToken();
        token.setUser(null);
        token.setExpiresAt(LocalDateTime.now().plusHours(1));

        when(authTokenRepository.findByToken("token")).thenReturn(Optional.of(token));

        // Act
        Optional<User> result = authService.getUserByToken("token");

        // Assert
        assertFalse(result.isPresent());
        verify(authTokenRepository, times(1)).findByToken("token");
    }

    @Test
    void testGetUserByToken_TokenExpiresExactlyNow() {
        // Arrange
        AuthToken token = new AuthToken();
        User user = new User();
        token.setUser(user);
        token.setExpiresAt(LocalDateTime.now()); // exactly now - considered expired

        when(authTokenRepository.findByToken("expired")).thenReturn(Optional.of(token));

        // Act
        Optional<User> result = authService.getUserByToken("expired");

        // Assert
        assertFalse(result.isPresent());
    }
}
