package com.ummm.dev4.marketing.controller;

import com.ummm.dev4.marketing.dto.AttendanceRequest;
import com.ummm.dev4.marketing.dto.EventRequest;
import com.ummm.dev4.marketing.dto.EventResponse;
import com.ummm.dev4.marketing.dto.ParticipantRequest;
import com.ummm.dev4.marketing.dto.ParticipantResponse;
import com.ummm.dev4.marketing.service.EventService;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.security.RequirePermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Event endpoints for marketing staff (permission EVENT_MANAGE).
@RestController
@RequestMapping("/api/v1/events")
@RequirePermission(Permissions.EVENT_MANAGE)
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    // Lists events, latest date first.
    @GetMapping
    public List<EventResponse> list() {
        return eventService.list();
    }

    @GetMapping("/{id}")
    public EventResponse get(@PathVariable Long id) {
        return eventService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse create(@Valid @RequestBody EventRequest request, Authentication authentication) {
        return eventService.create(request, actor(authentication));
    }

    @PutMapping("/{id}")
    public EventResponse update(@PathVariable Long id,
                                @Valid @RequestBody EventRequest request,
                                Authentication authentication) {
        return eventService.update(id, request, actor(authentication));
    }

    // The people registered for the event.
    @GetMapping("/{id}/participants")
    public List<ParticipantResponse> participants(@PathVariable Long id) {
        return eventService.participants(id);
    }

    // Registers an enquiry for the event.
    @PostMapping("/{id}/participants")
    @ResponseStatus(HttpStatus.CREATED)
    public ParticipantResponse register(@PathVariable Long id,
                                        @Valid @RequestBody ParticipantRequest request,
                                        Authentication authentication) {
        return eventService.register(id, request.refNo(), actor(authentication));
    }

    // Marks a registered person as attended or not attended.
    @PatchMapping("/{id}/participants/{refNo}")
    public ParticipantResponse setAttendance(@PathVariable Long id,
                                             @PathVariable String refNo,
                                             @Valid @RequestBody AttendanceRequest request,
                                             Authentication authentication) {
        return eventService.setAttendance(id, refNo, request.attended(), actor(authentication));
    }

    // The staff member's JWT subject, for the audit log.
    private static String actor(Authentication authentication) {
        return authentication == null ? "STAFF" : authentication.getName();
    }
}