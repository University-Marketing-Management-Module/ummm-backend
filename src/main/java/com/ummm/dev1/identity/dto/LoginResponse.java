package com.ummm.dev1.identity.dto;
import java.util.List;

public record LoginResponse(String accessToken, String refreshToken, String userType, List<String> roles, boolean mustChangePassword) {
    /** Kept so existing callers and tests that build a response by hand still compile. */
    public LoginResponse(String accessToken, String refreshToken, String userType, List<String> roles) {
        this(accessToken, refreshToken, userType, roles, false);
    }
}