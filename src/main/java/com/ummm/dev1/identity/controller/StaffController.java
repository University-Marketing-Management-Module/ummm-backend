package com.ummm.dev1.identity.controller;

import com.ummm.dev1.identity.dto.StaffCreateRequest;
import com.ummm.dev1.identity.dto.StaffResponse;
import com.ummm.dev1.identity.dto.StaffUpdateRequest;
import com.ummm.dev1.identity.service.StaffService;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.response.PageResponse;
import com.ummm.shared.security.RequirePermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** GET, POST, PUT /api/v1/admin/staff. Every method needs STAFF_MANAGE (FR-RTE-15, SRS 1.3). Owner: Dev1. */
@RestController
@RequestMapping(ApiPaths.BASE + "/admin/staff")
@RequirePermission(Permissions.STAFF_MANAGE)
public class StaffController {
    private final StaffService service;

    public StaffController(StaffService service) { this.service = service; }

    @GetMapping
    public PageResponse<StaffResponse> list(@RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return service.list(page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StaffResponse create(@Valid @RequestBody StaffCreateRequest request) { return service.create(request); }

    @PutMapping("/{id}")
    public StaffResponse update(@PathVariable Long id, @Valid @RequestBody StaffUpdateRequest request) {
        return service.update(id, request);
    }
}