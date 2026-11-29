package com.ummm.dev1.identity.controller;

import com.ummm.dev1.identity.dto.*;
import com.ummm.dev1.identity.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/** POST /api/v1/auth/login and /refresh (public). Owner: Dev1. */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) { return auth.login(request); }

    @PostMapping("/refresh")
    public RefreshResponse refresh(@Valid @RequestBody RefreshRequest request) { return auth.refresh(request); }
}