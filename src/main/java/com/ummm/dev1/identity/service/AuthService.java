package com.ummm.dev1.identity.service;

import com.ummm.dev1.identity.dto.*;
import com.ummm.dev1.identity.entity.Permission;
import com.ummm.dev1.identity.entity.Role;
import com.ummm.dev1.identity.entity.UserAccount;
import com.ummm.dev1.identity.repository.UserAccountRepository;
import com.ummm.shared.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Login and token refresh for staff and applicants (SRS 2.6). Owner: Dev1. */
@Service
public class AuthService {
    private final UserAccountRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserAccountRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest req) {
        UserAccount user = users.findByEmailIgnoreCase(req.email().trim())
                .filter(UserAccount::isEnabled)
                .filter(u -> encoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> unauthorized("Invalid email or password"));
        return new LoginResponse(accessToken(user), jwt.createRefreshToken(user.getId()),
                user.getUserType(), roleCodes(user), user.isMustChangePassword());
    }

    @Transactional(readOnly = true)
    public RefreshResponse refresh(RefreshRequest req) {
        Claims claims;
        try {
            claims = jwt.parse(req.refreshToken());
        } catch (JwtException | IllegalArgumentException e) {
            throw unauthorized("Invalid or expired refresh token");
        }
        if (!"refresh".equals(claims.get("tokenUse", String.class))) throw unauthorized("Invalid refresh token");
        UserAccount user = users.findById(Long.valueOf(claims.getSubject()))
                .filter(UserAccount::isEnabled)
                .orElseThrow(() -> unauthorized("Account not found or disabled"));
        return new RefreshResponse(accessToken(user));
    }

    private String accessToken(UserAccount user) {
        return jwt.createAccessToken(user.getId(), user.getEmail(), user.getUserType(),
                roleCodes(user), permissionCodes(user));
    }

    private List<String> roleCodes(UserAccount user) {
        return user.getRoles().stream().filter(Role::isEnabled).map(Role::getCode).sorted().toList();
    }

    private List<String> permissionCodes(UserAccount user) {
        return user.getRoles().stream().filter(Role::isEnabled)
                .flatMap(r -> r.getPermissions().stream()).map(Permission::getCode)
                .distinct().sorted().toList();
    }

    private ResponseStatusException unauthorized(String message) {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, message);
    }
}