package com.ummm.dev5.routing.controller;

import com.ummm.dev5.routing.dto.GroupRequest;
import com.ummm.dev5.routing.dto.GroupResponse;
import com.ummm.dev5.routing.dto.MemberRequest;
import com.ummm.dev5.routing.service.GroupService;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * Counsellor group endpoints (T1, RTE-13). All need the GROUP_MANAGE permission.
 *   GET  /api/v1/counsellor-groups              list groups with their members
 *   POST /api/v1/counsellor-groups              create a group
 *   PUT  /api/v1/counsellor-groups/{id}         update a group
 *   POST /api/v1/counsellor-groups/{id}/members add a counsellor / marketing officer
 * Used by the counsellor groups screen.
 */
@RestController
@RequestMapping(ApiPaths.BASE + "/counsellor-groups")
@RequirePermission(Permissions.GROUP_MANAGE)   // applies to every method in this class
public class CounsellorGroupController {

    private final GroupService service;

    public CounsellorGroupController(GroupService service) {
        this.service = service;
    }

    @GetMapping
    public List<GroupResponse> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)   // 201
    public GroupResponse create(@Valid @RequestBody GroupRequest req) {
        return service.create(req);
    }

    @PutMapping("/{id}")
    public GroupResponse update(@PathVariable Long id, @Valid @RequestBody GroupRequest req) {
        return service.update(id, req);
    }

    @PostMapping("/{id}/members")
    @ResponseStatus(HttpStatus.CREATED)   // 201
    public GroupResponse addMember(@PathVariable Long id, @Valid @RequestBody MemberRequest req) {
        return service.addMember(id, req);
    }
}