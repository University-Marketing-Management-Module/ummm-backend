package com.ummm.dev1.identity.controller;

import com.ummm.dev1.identity.dto.ChangePasswordRequest;
import com.ummm.dev1.identity.dto.ForgotPasswordRequest;
import com.ummm.dev1.identity.dto.ResetPasswordRequest;
import com.ummm.dev1.identity.service.PasswordService;
import com.ummm.shared.config.ApiPaths;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * POST /api/v1/me/change-password (signed in), /api/v1/auth/forgot-password and /auth/reset-password (public, see SecurityConfig).
 * No endpoint changes an email or phone (FR-ACC-04). Owner: Dev1.
 */
@RestController
@RequestMapping(ApiPaths.BASE)
public class PasswordController {
    private final PasswordService service;

    public PasswordController(PasswordService service) { this.service = service; }

    @PostMapping("/me/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void change(@Valid @RequestBody ChangePasswordRequest request) { service.changePassword(request); }

    @PostMapping("/auth/forgot-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void forgot(@Valid @RequestBody ForgotPasswordRequest request) { service.requestReset(request.email()); }

    @PostMapping("/auth/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@Valid @RequestBody ResetPasswordRequest request) { service.resetPassword(request); }
}