package com.ummm.shared.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;


import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/** Creates and checks JWTs. Access token carries id, type, roles and permissions (SRS 2.6). Owner: Dev1. */

public class JwtService {
    private final SecretKey key;
    private final long accessMinutes;
    private final long refreshDays;

    /** Short-lived signed token proving an OTP check passed (see OtpApi). Cannot be used to sign in. */
    public String createOtpToken(String channel, String target, String purpose, long minutes) {
        Instant now = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .claim("tokenUse", "otp")
                .claim("channel", channel)
                .claim("target", target)
                .claim("purpose", purpose)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(minutes, ChronoUnit.MINUTES)))
                .signWith(key)
                .compact();
    }

    /** Signed token for links in emails, for example the application link (FR-RTE-07). */
    public String createLinkToken(String refNo, String purpose, long days) {
        Instant now = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .claim("tokenUse", "link")
                .claim("refNo", refNo)
                .claim("purpose", purpose)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(days, ChronoUnit.DAYS)))
                .signWith(key)
                .compact();
    }

public JwtService(String secret, long accessMinutes, long refreshDays) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)); // secret must be 32+ characters
        this.accessMinutes = accessMinutes;
        this.refreshDays = refreshDays;
    }

    public String createAccessToken(long accountId, String email, String userType,
                                    List<String> roles, List<String> permissions) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(accountId))
                .claim("tokenUse", "access")
                .claim("email", email)
                .claim("type", userType)
                .claim("roles", roles)
                .claim("permissions", permissions)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessMinutes, ChronoUnit.MINUTES)))
                .signWith(key)
                .compact();
    }

    public String createRefreshToken(long accountId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(accountId))
                .claim("tokenUse", "refresh")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(refreshDays, ChronoUnit.DAYS)))
                .signWith(key)
                .compact();
    }

    /** Throws a JwtException if the token is invalid or expired. */
    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}