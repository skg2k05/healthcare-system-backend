package com.healthcare.healthcare_system.auth;

import org.springframework.dao.DataIntegrityViolationException;
import com.healthcare.healthcare_system.dto.AuthResponse;
import com.healthcare.healthcare_system.dto.LoginRequest;
import com.healthcare.healthcare_system.dto.RegisterRequest;
import com.healthcare.healthcare_system.exception.EmailAlreadyExistsException;
import com.healthcare.healthcare_system.model.User;
import com.healthcare.healthcare_system.repository.UserRepository;
import com.healthcare.healthcare_system.security.JwtUtil;

import org.springframework.security.authentication.BadCredentialsException;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthController(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    // LOGIN
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .filter(account -> passwordEncoder.matches(request.getPassword(), account.getPassword()))
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        return authenticate(user);
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new EmailAlreadyExistsException("Email already registered");
        }
        User user = new User(request.getName(), request.getEmail(), "CITIZEN",
                passwordEncoder.encode(request.getPassword()));
        try {
            return authenticate(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException conflict) {
            if (userRepository.findByEmail(user.getEmail()).isPresent()) {
                throw new EmailAlreadyExistsException("Email already registered");
            }
            throw conflict;
        }
    }

    private AuthResponse authenticate(User user) {
        String token = jwtUtil.generateToken(user.getEmail(), user.getRole());
        return new AuthResponse(token, user.getEmail(), user.getRole());
    }
}
