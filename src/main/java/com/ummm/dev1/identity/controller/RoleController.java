package com.ummm.dev1.identity.controller;

import com.ummm.dev1.identity.dto.EnabledRequest;
import com.ummm.dev1.identity.dto.RoleCreateRequest;
import com.ummm.dev1.identity.dto.RoleResponse;
import com.ummm.dev1.identity.dto.RoleUpdateRequest;
import com.ummm.dev1.identity.service.RoleService;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** GET, POST, PUT /api/v1/admin/roles and PATCH /{id}/enabled. Every method needs ROLE_MANAGE (FR-RTE-15). Owner: Dev1. */
@RestController
@RequestMapping(ApiPaths.BASE + "/admin/roles")
@RequirePermission(Permissions.ROLE_MANAGE)
public class RoleController {
    private final RoleService service;

    public RoleController(RoleService service) { this.service = service; }

    @GetMapping
    public List<RoleResponse> list() { return service.list(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoleResponse create(@Valid @RequestBody RoleCreateRequest request) { return service.create(request); }

    @PutMapping("/{id}")
    public RoleResponse update(@PathVariable Long id, @Valid @RequestBody RoleUpdateRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/enabled")
    public RoleResponse setEnabled(@PathVariable Long id, @Valid @RequestBody EnabledRequest request) {
        return service.setEnabled(id, request.enabled());
    }
}