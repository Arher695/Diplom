package com.example.storagecloud4.service;

import com.example.storagecloud4.model.User;
import com.example.storagecloud4.repository.UserRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
public class DataInitializer {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void init() {
        long count = userRepository.count();
        if (count == 0) {
            User admin = new User();
            admin.setLogin("admin");
            admin.setPasswordHash(passwordEncoder.encode("admin123"));
            admin.setRole("ADMIN");
            userRepository.save(admin);

            User user = new User();
            user.setLogin("user");
            user.setPasswordHash(passwordEncoder.encode("user123"));
            user.setRole("USER");
            userRepository.save(user);
            
            System.out.println("=== DataInitializer: Created default users (admin/admin123, user/user123) ===");
        } else {
            System.out.println("=== DataInitializer: Users already exist (count: " + count + ") ===");
        }
    }
}