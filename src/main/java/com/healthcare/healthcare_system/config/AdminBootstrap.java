package com.healthcare.healthcare_system.config;

import com.healthcare.healthcare_system.model.User;
import com.healthcare.healthcare_system.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@Profile("!demo")
public class AdminBootstrap {
    @Bean
    ApplicationRunner provisionAdmin(UserRepository users, PasswordEncoder encoder,
                                     @Value("${ADMIN_EMAIL:}") String email,
                                     @Value("${ADMIN_PASSWORD:}") String password) {
        return args -> {
            if (email.isBlank() && password.isBlank()) return;
            if (email.isBlank() || password.isBlank() || password.length() < 12) {
                throw new IllegalStateException("Set ADMIN_EMAIL and a password of at least 12 characters");
            }
            var existing = users.findByEmail(email);
            if (existing.isEmpty()) {
                users.save(new User("Clinic admin", email, "ADMIN", encoder.encode(password)));
            } else if (!existing.get().getRole().equals("ADMIN")) {
                throw new IllegalStateException("Admin email belongs to an existing non-admin account");
            }
        };
    }
}
