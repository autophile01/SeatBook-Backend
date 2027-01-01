package com.aishwarya.seatbooking.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.aishwarya.seatbooking.dto.RegisterRequest;
import com.aishwarya.seatbooking.dto.LoginRequest;
import com.aishwarya.seatbooking.dto.RegisterResponse;
import com.aishwarya.seatbooking.dto.LoginResponse;

import com.aishwarya.seatbooking.entity.AppUser;
import com.aishwarya.seatbooking.service.AuthService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    //@Valid annotation triggers the validation annotations we added to RegisterRequest.
    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        AppUser user = authService.register(request);

        RegisterResponse response = new RegisterResponse(
                "User registered successfully",
                user.getId()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        String token = authService.login(request);

        LoginResponse response = new LoginResponse(token);

        return ResponseEntity.ok(response);
    }
}