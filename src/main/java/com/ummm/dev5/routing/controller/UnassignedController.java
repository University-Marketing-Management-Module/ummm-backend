package com.ummm.dev5.routing.controller;

import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev5.routing.service.UnassignedService;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiPaths.BASE + "/assignments/unassigned")
public class UnassignedController {
    private final UnassignedService service;

    public UnassignedController(UnassignedService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(Permissions.ASSIGN_OVERRIDE) // only people who can assign
    public List<EnquiryApi.EnquiryDto> list() {
        return service.list();
    }
}