package com.ummm.dev3.communication.controller;

import com.ummm.dev3.communication.dto.ChatMessageRequest;
import com.ummm.dev3.communication.dto.ChatReply;
import com.ummm.dev3.communication.dto.ChatSessionDto;
import com.ummm.dev3.communication.service.ChatbotService;
import com.ummm.shared.permissions.Permissions;
import com.ummm.shared.response.PageResponse;
import com.ummm.shared.security.RequirePermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Public chat endpoints and the staff review list (FR-COM-08, 09). */
@RestController
@RequestMapping("/api/v1/chatbot/sessions")
public class ChatbotController {

    private final ChatbotService service;

    public ChatbotController(ChatbotService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChatReply start() {
        return service.start();
    }

    @PostMapping("/{sessionId}/messages")
    public ChatReply message(@PathVariable String sessionId, @Valid @RequestBody ChatMessageRequest request) {
        return service.reply(sessionId, request.message(), request.refNo());
    }

    /** SecurityConfig leaves /chatbot/** public, so this annotation is what protects the list. */
    @GetMapping
    @RequirePermission(Permissions.CHAT_REVIEW)
    public PageResponse<ChatSessionDto> list(@RequestParam(required = false) Boolean handedOver,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return service.list(handedOver, page, size);
    }
}
