package com.ummm.dev1.identity.dto;

import java.util.List;

public record StaffResponse(Long id, String email, String fullName, boolean enabled, List<String> roles) {}