package com.ummm.dev1.identity.dto;

import java.util.List;

public record RoleResponse(Long id, String code, String name, boolean enabled, List<String> permissions) {}