package com.ummm.dev1.identity.service;

import com.ummm.dev1.identity.dto.StaffCreateRequest;
import com.ummm.dev1.identity.dto.StaffResponse;
import com.ummm.dev1.identity.dto.StaffUpdateRequest;
import com.ummm.dev1.identity.entity.Role;
import com.ummm.dev1.identity.entity.UserAccount;
import com.ummm.dev1.identity.repository.RoleRepository;
import com.ummm.dev1.identity.repository.UserAccountRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.shared.response.PageResponse;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Staff account management (FR-RTE-15, SRS 1.3). Every change is audited. Passwords are stored with BCrypt and never returned or logged.
 * Owner: Dev1.
 */
@Service
public class StaffService {
    private static final String STAFF = "STAFF";
    private static final String ADMIN = "ADMIN";

    private final UserAccountRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;
    private final AuditApi audit;

    public StaffService(UserAccountRepository users, RoleRepository roles, PasswordEncoder encoder, AuditApi audit) {
        this.users = users;
        this.roles = roles;
        this.encoder = encoder;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<StaffResponse> list(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<UserAccount> result = users.findByUserType(STAFF, PageRequest.of(safePage, safeSize, Sort.by("email")));
        List<StaffResponse> content = result.getContent().stream().map(this::toResponse).toList();
        return new PageResponse<>(content, result.getNumber(), result.getSize(), (int) result.getTotalElements());
    }

    @Transactional
    public StaffResponse create(StaffCreateRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        PasswordPolicy.check(request.password());
        Set<Role> assigned = resolveRoles(request.roles());

        UserAccount user = new UserAccount();
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setUserType(STAFF);
        user.setEnabled(true);
        user.setMustChangePassword(true);
        user.getRoles().addAll(assigned);
        UserAccount saved = users.save(user);

        audit.log(CurrentAccount.actor(), "STAFF_CREATED", STAFF, String.valueOf(saved.getId()), "roles=" + roleCodes(saved));
        return toResponse(saved);
    }

    @Transactional
    public StaffResponse update(Long id, StaffUpdateRequest request) {
        UserAccount user = find(id);
        Set<Role> assigned = resolveRoles(request.roles());
        boolean enabled = request.enabled();
        String actor = CurrentAccount.actor();

        if (!enabled && actor.equals(String.valueOf(id))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot disable your own account");
        }
        boolean willBeAdmin = enabled && assigned.stream().anyMatch(r -> ADMIN.equals(r.getCode()) && r.isEnabled());
        if (isActiveAdmin(user) && !willBeAdmin && users.countEnabledAdmins() <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "At least one enabled administrator must remain");
        }

        user.setFullName(request.fullName().trim());
        user.setEnabled(enabled);
        user.getRoles().clear();
        user.getRoles().addAll(assigned);
        UserAccount saved = users.save(user);

        audit.log(actor, "STAFF_UPDATED", STAFF, String.valueOf(saved.getId()),
                "enabled=" + enabled + " roles=" + roleCodes(saved));
        return toResponse(saved);
    }

    /** Only staff accounts can be managed here. Applicant ids look like "not found". */
    private UserAccount find(Long id) {
        return users.findById(id)
                .filter(u -> STAFF.equals(u.getUserType()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff account not found"));
    }

    private boolean isActiveAdmin(UserAccount user) {
        return user.isEnabled()
                && user.getRoles().stream().anyMatch(r -> ADMIN.equals(r.getCode()) && r.isEnabled());
    }

    /** Looks up every role code. Unknown or disabled roles are rejected with a clear message. */
    private Set<Role> resolveRoles(List<String> codes) {
        Set<Role> found = new HashSet<>();
        for (String raw : codes) {
            String code = raw.trim();
            Role role = roles.findByCode(code)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown role: " + code));
            if (!role.isEnabled()) {
                throw new IllegalArgumentException("Role is disabled: " + code);
            }
            found.add(role);
        }
        return found;
    }

    private List<String> roleCodes(UserAccount user) {
        return user.getRoles().stream().map(Role::getCode).sorted().toList();
    }

    private StaffResponse toResponse(UserAccount user) {
        return new StaffResponse(user.getId(), user.getEmail(), user.getFullName(), user.isEnabled(), roleCodes(user));
    }
}