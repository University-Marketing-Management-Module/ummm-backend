package com.ummm.dev1.identity.service;

import com.ummm.dev1.identity.dto.RoleCreateRequest;
import com.ummm.dev1.identity.dto.RoleResponse;
import com.ummm.dev1.identity.dto.RoleUpdateRequest;
import com.ummm.dev1.identity.entity.Permission;
import com.ummm.dev1.identity.entity.Role;
import com.ummm.dev1.identity.repository.PermissionRepository;
import com.ummm.dev1.identity.repository.RoleRepository;
import com.ummm.dev5.audit.api.AuditApi;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Create, edit and enable or disable roles without changing code (FR-RTE-15, SRS 1.3). Every change is audited. Owner: Dev1. */
@Service
public class RoleService {
    private static final String ADMIN = "ADMIN";
    private static final String ENTITY = "ROLE";

    private final RoleRepository roles;
    private final PermissionRepository permissions;
    private final AuditApi audit;

    public RoleService(RoleRepository roles, PermissionRepository permissions, AuditApi audit) {
        this.roles = roles;
        this.permissions = permissions;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> list() {
        return roles.findAll(Sort.by("code")).stream().map(this::toResponse).toList();
    }

    @Transactional
    public RoleResponse create(RoleCreateRequest request) {
        if (roles.findByCode(request.code()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A role with this code already exists");
        }
        Role role = new Role();
        role.setCode(request.code());
        role.setName(request.name().trim());
        role.getPermissions().addAll(resolve(request.permissions()));
        Role saved = roles.save(role);
        audit.log(CurrentAccount.actor(), "ROLE_CREATED", ENTITY, saved.getCode(), "permissions=" + codes(saved));
        return toResponse(saved);
    }

    @Transactional
    public RoleResponse update(Long id, RoleUpdateRequest request) {
        Role role = find(id);
        Set<Permission> wanted = resolve(request.permissions());
        if (ADMIN.equals(role.getCode())) {
            Set<String> wantedCodes = wanted.stream().map(Permission::getCode).collect(Collectors.toSet());
            if (!wantedCodes.contains("ROLE_MANAGE") || !wantedCodes.contains("STAFF_MANAGE")) {
                throw new IllegalArgumentException("The ADMIN role must keep ROLE_MANAGE and STAFF_MANAGE");
            }
        }
        role.setName(request.name().trim());
        role.getPermissions().clear();
        role.getPermissions().addAll(wanted);
        Role saved = roles.save(role);
        audit.log(CurrentAccount.actor(), "ROLE_UPDATED", ENTITY, saved.getCode(), "permissions=" + codes(saved));
        return toResponse(saved);
    }

    @Transactional
    public RoleResponse setEnabled(Long id, boolean enabled) {
        Role role = find(id);
        if (!enabled && ADMIN.equals(role.getCode())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The ADMIN role cannot be disabled");
        }
        role.setEnabled(enabled);
        Role saved = roles.save(role);
        audit.log(CurrentAccount.actor(), enabled ? "ROLE_ENABLED" : "ROLE_DISABLED", ENTITY, saved.getCode(), "enabled=" + enabled);
        return toResponse(saved);
    }

    private Role find(Long id) {
        return roles.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Role not found"));
    }

    /** Turns permission codes into entities. Unknown codes are rejected with a clear message. */
    private Set<Permission> resolve(List<String> requested) {
        Set<String> wanted = requested.stream().map(String::trim).collect(Collectors.toSet());
        List<Permission> found = permissions.findByCodeIn(wanted);
        Set<String> foundCodes = found.stream().map(Permission::getCode).collect(Collectors.toSet());
        Set<String> missing = new HashSet<>(wanted);
        missing.removeAll(foundCodes);
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("Unknown permission codes: " + missing);
        }
        return new HashSet<>(found);
    }

    private List<String> codes(Role role) {
        return role.getPermissions().stream().map(Permission::getCode).sorted().toList();
    }

    private RoleResponse toResponse(Role role) {
        return new RoleResponse(role.getId(), role.getCode(), role.getName(), role.isEnabled(), codes(role));
    }
}