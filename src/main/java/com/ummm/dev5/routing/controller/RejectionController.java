package com.ummm.dev5.routing.controller;

import com.ummm.dev5.routing.dto.RejectionRequest;
import com.ummm.dev5.routing.dto.RejectionResponse;
import com.ummm.dev5.routing.service.RejectionService;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** POST /api/v1/rejections. No PUT or DELETE: a rejection cannot be cancelled. RTE-10. */
@RestController
@RequestMapping(ApiPaths.BASE + "/rejections")
public class RejectionController {

    private final RejectionService service;

    public RejectionController(RejectionService service) {
        this.service = service;
    }

    /** 201 created; 400 bad input; 404 unknown application; 409 already rejected. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(Permissions.ENQUIRY_REJECT)
    public RejectionResponse reject(@Valid @RequestBody RejectionRequest req) {
        return service.reject(req.entityType(), req.refNo(), req.reason());
    }
}