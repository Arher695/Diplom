package com.example.storagecloud4.filter;

import com.example.storagecloud4.service.AuthService;
import com.example.storagecloud4.util.AppLogger;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class AuthTokenFilter extends OncePerRequestFilter {

    private final AuthService authService;

    public AuthTokenFilter(AuthService authService) {
        this.authService = authService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {
        AppLogger.debug("=== AuthTokenFilter: Request Started ===");
        AppLogger.debug("Request Method: {}", request.getMethod());
        AppLogger.debug("Request URI: {}", request.getRequestURI());
        AppLogger.debug("Request URL: {}", request.getRequestURL().toString());
        
        String authHeader = request.getHeader("auth-token");

        AppLogger.debug("AuthTokenFilter received auth header: {}", authHeader);

        if (authHeader == null || authHeader.isEmpty()) {
            AppLogger.warn("AuthTokenFilter: No auth-token header found!");
        } else {
            // Удаляем префикс Bearer если он есть (frontend добавляет Bearer к токену)
            String token = authHeader.startsWith("Bearer ") ? authHeader.substring(7) : authHeader;
            AppLogger.debug("AuthTokenFilter extracted token: {}", token);
            
            // Проверяем токен и загружаем пользователя
            authService.getUserByToken(token)
                    .ifPresent(user -> {
                        AppLogger.info("AuthTokenFilter authenticated user: {}", user.getLogin());
                        UsernamePasswordAuthenticationToken authToken =
                                new UsernamePasswordAuthenticationToken(
                                        user.getLogin(),
                                        null,
                                        java.util.Collections.emptyList()
                                );

                        authToken.setDetails(
                                new WebAuthenticationDetailsSource().buildDetails(request)
                        );

                        SecurityContextHolder.getContext().setAuthentication(authToken);
                        AppLogger.info("AuthTokenFilter: Authentication set for user: {}", user.getLogin());
                    });
            
            // Проверяем, была ли аутентификация
            if (SecurityContextHolder.getContext().getAuthentication() == null) {
                AppLogger.warn("AuthTokenFilter: Authentication failed for token: {}", token);
            } else {
                AppLogger.debug("AuthTokenFilter: Authentication successful");
            }
        }

        AppLogger.debug("=== AuthTokenFilter: Calling chain.doFilter() ===");
        chain.doFilter(request, response);
        AppLogger.debug("=== AuthTokenFilter: Request Completed ===");
    }
}
