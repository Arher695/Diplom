package com.example.storagecloud4.service;

import com.example.storagecloud4.controller.AuthController;
import com.example.storagecloud4.model.AuthToken;
import com.example.storagecloud4.model.User;
import com.example.storagecloud4.repository.AuthTokenRepository;
import com.example.storagecloud4.repository.UserRepository;
import com.example.storagecloud4.util.AppLogger;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final AuthTokenRepository authTokenRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, AuthTokenRepository authTokenRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.authTokenRepository = authTokenRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Optional<AuthController.LoginResponse> login(AuthController.LoginRequest request) {
        String login = request.login();
        String password = request.password();

        AppLogger.debug("AuthService: checking credentials for user: {}", login);

        User user = userRepository.findByLogin(login)
            .filter(u -> passwordEncoder.matches(password, u.getPasswordHash()))
            .orElse(null);

        if (user == null) {
            AppLogger.warn("AuthService: invalid credentials for user: {}", login);
            return Optional.empty();
        }

        String token = UUID.randomUUID().toString();
        AuthToken authToken = new AuthToken();
        authToken.setUser(user);
        authToken.setToken(token);
        authToken.setExpiresAt(LocalDateTime.now().plusHours(1));

        authTokenRepository.save(authToken);

        AppLogger.info("AuthService: user logged in, token generated: {}", token);
        return Optional.of(new AuthController.LoginResponse(token));
    }

    public void logout(String token) {
        AppLogger.debug("AuthService: logout request for token: {}", token);
        authTokenRepository.deleteByToken(token);
    }

    @Transactional
    public Optional<User> getUserByToken(String token) {
        AppLogger.debug("=== AuthService.getUserByToken() called ===");
        AppLogger.debug("Token received: {}", token);
        
        Optional<AuthToken> authTokenOpt = authTokenRepository.findByToken(token);
        
        if (authTokenOpt.isEmpty()) {
            AppLogger.warn("AuthService: token not found: {}", token);
            return Optional.empty();
        }
        
        AuthToken authToken = authTokenOpt.get();
        User user = authToken.getUser();
        
        if (user == null) {
            AppLogger.warn("AuthService: user not found in auth token");
            return Optional.empty();
        }
        
        AppLogger.debug("AuthToken found: id={}, user_id={}, expires_at={}", 
            authToken.getId(), user.getId(), authToken.getExpiresAt());
        
        if (authToken.getExpiresAt().isBefore(LocalDateTime.now()) || authToken.getExpiresAt().equals(LocalDateTime.now())) {
            AppLogger.warn("AuthService: token expired: {} (expires at: {})", token, authToken.getExpiresAt());
            return Optional.empty();
        }
        
        AppLogger.info("AuthService: token valid for user: {}", user.getLogin());
        AppLogger.debug("=== AuthService.getUserByToken() completed ===");
        return Optional.of(user);
    }
}
