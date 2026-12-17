package com.gaselvolcan.auth.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gaselvolcan.auth.dto.LoginRequest;
import com.gaselvolcan.auth.dto.LoginResponse;
import com.gaselvolcan.auth.dto.RegistroRequest;
import com.gaselvolcan.auth.dto.TokenValidadoResponse;
import com.gaselvolcan.auth.service.AuthService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request);
    }

    @PostMapping("/registro")
    public ResponseEntity<LoginResponse> registrar(@Valid @RequestBody RegistroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(auth.registrar(request));
    }

    @PostMapping("/validar")
    public TokenValidadoResponse validar(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return auth.validar(authorization);
    }
}
