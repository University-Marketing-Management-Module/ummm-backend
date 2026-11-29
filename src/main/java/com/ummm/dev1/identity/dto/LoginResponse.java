package com.ummm.dev1.identity.dto;
import java.util.List;
public record LoginResponse(String accessToken, String refreshToken, String userType, List<String> roles) {}