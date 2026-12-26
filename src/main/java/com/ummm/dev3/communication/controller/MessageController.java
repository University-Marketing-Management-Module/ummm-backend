
package com.ummm.dev3.communication.controller;

import com.ummm.dev3.communication.dto.MessageRequest;
import com.ummm.dev3.communication.dto.MessageResponse;
import com.ummm.dev3.communication.service.MessageService;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.response.PageResponse;
import com.ummm.shared.security.RequirePermission;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * REST endpoints for counsellor messaging and message history.
 * Calls MessageService.
 * Covers FR-COM-03.
 */
@RestController
@RequestMapping("/api/v1/messages")
@RequirePermission(Permissions.MESSAGE_SEND)
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    /**
     * Sends an email to a student using their reference number.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse send(
            @Valid @RequestBody MessageRequest request,
            Authentication authentication) {

        return messageService.send(request, actor(authentication));
    }

    /**
     * Retrieves message history with optional status and reference filters.
     */
    @GetMapping
    public PageResponse<MessageResponse> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String referenceNumber,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return messageService.list(
                status, referenceNumber, page, size);
    }

    /**
     * Retries a previously failed email.
     */
    @PostMapping("/{id}/retry")
    public MessageResponse retry(
            @PathVariable Long id,
            Authentication authentication) {

        return messageService.retry(id, actor(authentication));
    }

    /**
     * Gets the authenticated staff member for audit logging.
     */
    private static String actor(Authentication authentication) {
        return authentication == null
                ? "STAFF"
                : authentication.getName();
    }
}
