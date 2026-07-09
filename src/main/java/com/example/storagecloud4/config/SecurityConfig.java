package com.example.storagecloud4.config;

import com.example.storagecloud4.filter.AuthTokenFilter;
import com.example.storagecloud4.service.AuthService;
import com.example.storagecloud4.util.AppLogger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public AuthTokenFilter authTokenFilter(AuthService authService) {
        return new AuthTokenFilter(authService);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, AuthTokenFilter authTokenFilter) throws Exception {
        AppLogger.debug("=== SecurityFilterChain: Building filter chain ===");
        
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(authTokenFilter, UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> {
                    AppLogger.debug("=== SecurityFilterChain: Configuring authorization ===");
                    
                    auth
                        .requestMatchers("/login", "/logout", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .anyRequest().authenticated();
                    
                    AppLogger.debug("=== SecurityFilterChain: Authorization configured ===");
                });

        AppLogger.debug("=== SecurityFilterChain: Filter chain built ===");
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}