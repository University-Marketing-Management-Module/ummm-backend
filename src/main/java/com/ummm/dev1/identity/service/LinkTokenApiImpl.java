package com.ummm.dev1.identity.service;

import com.ummm.dev1.identity.api.LinkTokenApi;
import com.ummm.shared.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Optional;

/** Signed, time-limited tokens for email links (FR-RTE-07, FR-APP-01). Single-use and revocation come in a later sprint. Owner: Dev1. */
@Service
public class LinkTokenApiImpl implements LinkTokenApi {
    private final JwtService jwt;
    private final long days;

    public LinkTokenApiImpl(JwtService jwt, @Value("${ummm.link-token-days:7}") long days) {
        this.jwt = jwt;
        this.days = days;
    }

    @Override public String issue(String refNo, String purpose) {
        return jwt.createLinkToken(refNo, purpose, days);
    }

    @Override public Optional<LinkTokenInfo> validate(String linkToken, String expectedPurpose) {
        if (linkToken == null || linkToken.isBlank()) return Optional.empty();
        try {
            Claims claims = jwt.parse(linkToken);
            if (!"link".equals(claims.get("tokenUse", String.class))) return Optional.empty();
            String purpose = claims.get("purpose", String.class);
            if (expectedPurpose != null && !expectedPurpose.equals(purpose)) return Optional.empty();
            return Optional.of(new LinkTokenInfo(claims.get("refNo", String.class), purpose));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}