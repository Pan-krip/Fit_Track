package org.example.fittrack.service;

import org.example.fittrack.model.User;
import org.example.fittrack.repository.UserRepository;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class RegistrationService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public RegistrationService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public User register(
            String fullName,
            String email,
            String password) {

        // Validate required fields
        if (fullName == null || fullName.isBlank()
                || email == null || email.isBlank()
                || password == null || password.isBlank()) {

            throw new IllegalArgumentException(
                    "All registration fields are required");
        }

        // Basic password length validation
        if (password.length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters");
        }

        // Normalize email
        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        if (!normalizedEmail.matches(
                "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            throw new IllegalArgumentException(
                    "Invalid email address");
        }

        // Prevent duplicate accounts
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalStateException(
                    "Email is already registered");
        }

        // Create new CLIENT
        User user = new User(
                fullName.trim(),
                normalizedEmail
        );

        // Store hashed password, never plain text
        user.setPasswordHash(passwordEncoder.encode(password));

        return userRepository.save(user);
    }
}
