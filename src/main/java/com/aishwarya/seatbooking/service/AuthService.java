package com.aishwarya.seatbooking.service;

import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import com.aishwarya.seatbooking.dto.LoginRequest;

import com.aishwarya.seatbooking.dto.RegisterRequest;
import com.aishwarya.seatbooking.entity.AppUser;
import com.aishwarya.seatbooking.enums.Role;
import com.aishwarya.seatbooking.repository.AppUserRepository;

@Service
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(AppUserRepository appUserRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AppUser register(RegisterRequest request) {

        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

        // Check whether email already exists
        if (appUserRepository.findByEmail(email).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered"
            );
        }

        // Create new user
        AppUser user = new AppUser();
        user.setEmail(email);

        // Encrypt password using BCrypt
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        // Every new registration gets USER role
        user.setRole(Role.USER);

        return appUserRepository.save(user);
    }

    public String login(LoginRequest request) {

        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

        // Verify email and password using Spring Security
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        email,
                        request.getPassword()
                )
        );

        // Fetch authenticated user's details
        AppUser user = appUserRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Generate JWT token
        return jwtService.generateToken(user.getEmail(), user.getRole());
    }
}