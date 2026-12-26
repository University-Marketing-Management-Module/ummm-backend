
package com.ummm.dev3.communication.controller;

import com.ummm.dev3.communication.dto.MessageRequest;
import com.ummm.dev3.communication.dto.MessageResponse;
import com.ummm.dev3.communication.service.MessageService;
import com.ummm.shared.config.SecurityConfig;
import com.ummm.shared.response.PageResponse;
import com.ummm.shared.security.JwtService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MessageController.class)
@Import(SecurityConfig.class)
class MessageControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtService jwt;

    @MockBean
    private MessageService messageService;

    /**
     * Creates an authenticated staff JWT with MESSAGE_SEND permission.
     */
    private String bearer() {
        return "Bearer " + jwt.createAccessToken(
                1L,
                "tester@ummm.test",
                "STAFF",
                List.of("ADMIN"),
                List.of("MESSAGE_SEND")
        );
    }

    /**
     * Creates a sample message response for controller tests.
     */
    private MessageResponse sampleMessage() {
        return new MessageResponse(
                1L,
                "MSG-001",
                "student@example.com",
                "Application Follow-up",
                "EMAIL",
                "SENT",
                null,
                OffsetDateTime.now(),
                OffsetDateTime.now()
        );
    }

    /**
     * Tests POST /api/v1/messages.
     * FR-COM-03.
     */
    @Test
    void shouldSendCounsellorMessage() throws Exception {

        when(messageService.send(
                any(MessageRequest.class),
                anyString()
        )).thenReturn(sampleMessage());

        mvc.perform(post("/api/v1/messages")
                        .header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "refNo": "ENQ-1042",
                                    "subject": "Application Follow-up",
                                    "messageBody": "Please provide your missing documents."
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.messageId").value("MSG-001"))
                .andExpect(jsonPath("$.recipient")
                        .value("student@example.com"))
                .andExpect(jsonPath("$.status").value("SENT"));

        verify(messageService).send(
                any(MessageRequest.class),
                anyString()
        );
    }

    /**
     * Tests GET /api/v1/messages with status and reference filters.
     * FR-COM-03.
     */
    @Test
    void shouldGetMessageHistory() throws Exception {

        when(messageService.list(
                eq("SENT"),
                eq("ENQ-1042"),
                eq(0),
                eq(20)
        )).thenReturn(new PageResponse<>(
                List.of(sampleMessage()),
                0,
                20,
                1
        ));

        mvc.perform(get("/api/v1/messages")
                        .header("Authorization", bearer())
                        .param("status", "SENT")
                        .param("referenceNumber", "ENQ-1042"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].messageId")
                        .value("MSG-001"))
                .andExpect(jsonPath("$.content[0].status")
                        .value("SENT"));

        verify(messageService).list(
                "SENT",
                "ENQ-1042",
                0,
                20
        );
    }

    /**
     * Tests POST /api/v1/messages/{id}/retry.
     * FR-COM-03.
     */
    @Test
    void shouldRetryFailedMessage() throws Exception {

        MessageResponse retriedMessage = new MessageResponse(
                1L,
                "MSG-001",
                "student@example.com",
                "Application Follow-up",
                "EMAIL",
                "SENT",
                null,
                OffsetDateTime.now(),
                OffsetDateTime.now()
        );

        when(messageService.retry(eq(1L), anyString()))
                .thenReturn(retriedMessage);

        mvc.perform(post("/api/v1/messages/1/retry")
                        .header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("SENT"));

        verify(messageService).retry(eq(1L), anyString());
    }

    /**
     * Tests that unauthenticated users cannot access message history.
     */
    @Test
    void shouldRejectRequestWithoutAuthentication() throws Exception {

        mvc.perform(get("/api/v1/messages"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(messageService);
    }
}
