package com.ummm.dev3.communication.controller;

import com.ummm.dev3.communication.dto.ReminderRuleDto;
import com.ummm.dev3.communication.service.ReminderRuleService;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** GET and PUT /api/v1/admin/reminder-rules (FR-COM-02). */
@RestController
@RequestMapping("/api/v1/admin/reminder-rules")
@RequirePermission(Permissions.TEMPLATE_MANAGE)
public class ReminderRuleController {

    private final ReminderRuleService service;

    public ReminderRuleController(ReminderRuleService service) {
        this.service = service;
    }

    @GetMapping
    public List<ReminderRuleDto> list() {
        return service.list();
    }

    @PutMapping
    public List<ReminderRuleDto> update(@RequestBody List<ReminderRuleDto> changes, Authentication auth) {
        return service.update(changes, auth == null ? "STAFF" : auth.getName());
    }
}
