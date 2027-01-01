package com.ummm.dev5.registration.controller;

import com.ummm.dev5.registration.dto.*;
import com.ummm.dev5.registration.service.RegistrationService;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.response.PageResponse;
import com.ummm.shared.security.RequirePermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiPaths.BASE)
public class RegistrationController {
    private final RegistrationService service;

    public RegistrationController(RegistrationService service) {
        this.service = service;
    }

    @GetMapping("/registration")
    @RequirePermission(Permissions.REGISTRATION_MANAGE)
    public PageResponse<RegistrationResponse> list(@RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "10") int size) {
        return service.list(page, size);
    }

    @GetMapping("/students/{applicationId}")
    @RequirePermission(Permissions.REGISTRATION_MANAGE)
    public RegistrationResponse get(@PathVariable Long applicationId) {
        return service.get(applicationId);
    }

    @PatchMapping("/registration/{applicationId}")
    @RequirePermission(Permissions.REGISTRATION_MANAGE)
    public RegistrationResponse update(@PathVariable Long applicationId,
                                       @Valid @RequestBody RegistrationUpdateRequest req) {
        return service.update(applicationId, req);
    }
}