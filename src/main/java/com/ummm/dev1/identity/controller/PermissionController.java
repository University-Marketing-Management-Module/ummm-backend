package com.ummm.dev1.identity.controller;

import com.ummm.dev1.identity.dto.PermissionResponse;
import com.ummm.dev1.identity.repository.PermissionRepository;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** GET /api/v1/admin/permissions lists the fixed permission codes (needs ROLE_MANAGE). Owner: Dev1. */
@RestController
@RequestMapping(ApiPaths.BASE + "/admin/permissions")
public class PermissionController {
    private final PermissionRepository permissions;

    public PermissionController(PermissionRepository permissions) { this.permissions = permissions; }

    @GetMapping
    @RequirePermission(Permissions.ROLE_MANAGE)
    public List<PermissionResponse> list() {
        return permissions.findAll(Sort.by("code")).stream()
                .map(p -> new PermissionResponse(p.getCode(), p.getDescription()))
                .toList();
    }
}