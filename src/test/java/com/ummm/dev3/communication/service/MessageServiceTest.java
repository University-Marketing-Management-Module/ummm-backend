
package com.ummm.dev3.communication.service;

import com.ummm.dev1.identity.api.RecipientApi;
import com.ummm.dev3.communication.dto.MessageRequest;
import com.ummm.dev3.communication.entity.MessageLog;
import com.ummm.dev3.communication.repository.MessageLogRepository;
import com.ummm.dev5.audit.api.AuditApi;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MessageServiceTest {

    @Mock
    private MessageLogService messageLogService;

    @Mock
    private MessageLogRepository messageLogRepository;

    @Mock
    private EmailAdapter emailAdapter;

    @Mock
    private RecipientApi recipientApi;

    @Mock
    private AuditApi auditApi;

    @InjectMocks
    private MessageService messageService;

    private MessageRequest request;
    private MessageLog messageLog;

    @BeforeEach
    void setUp() {

        request = new MessageRequest(
                "ENQ-1042",
                "Application Follow-up",
                "Please provide your missing documents."
        );

        messageLog = new MessageLog();

        ReflectionTestUtils.setField(messageLog, "id", 1L);

        messageLog.setMessageId("MSG-001");
        messageLog.setReferenceNumber("ENQ-1042");
        messageLog.setRecipient("student@example.com");
        messageLog.setSubject("Application Follow-up");
        messageLog.setMessageBody(
                "Please provide your missing documents.");
        messageLog.setChannel("EMAIL");
        messageLog.setTemplateCode("COUNSELLOR_MESSAGE");
        messageLog.setStatus("PENDING");
    }

    @Test
    void shouldSendCounsellorMessage() {

        when(recipientApi.resolve(
                "ENQ-1042", "COUNSELLOR_MESSAGE"))
                .thenReturn(new RecipientApi.RecipientResult(
                        "student@example.com",
                        "EMAIL",
                        true,
                        "Allowed"
                ));

        when(messageLogService.createCounsellorMessage(
                "ENQ-1042",
                "student@example.com",
                "Application Follow-up",
                "Please provide your missing documents."))
                .thenReturn(messageLog);

        when(messageLogService.updateMessageStatus(
                1L, "SENT", null))
                .thenAnswer(invocation -> {
                    messageLog.setStatus("SENT");
                    return messageLog;
                });

        var response = messageService.send(request, "counsellor");

        assertNotNull(response);
        assertEquals("SENT", response.status());
        assertEquals("student@example.com", response.recipient());
        assertEquals("Application Follow-up", response.subject());

        verify(recipientApi).resolve(
                "ENQ-1042", "COUNSELLOR_MESSAGE");

        verify(emailAdapter).sendEmail(
                "student@example.com",
                "Application Follow-up",
                "Please provide your missing documents."
        );

        verify(auditApi).log(
                eq("counsellor"),
                eq("COUNSELLOR_MESSAGE_SEND"),
                eq("MESSAGE"),
                eq("ENQ-1042"),
                contains("SENT")
        );
    }

    @Test
    void shouldRejectMessageWhenRecipientIsNotAllowed() {

        when(recipientApi.resolve(
                "ENQ-1042", "COUNSELLOR_MESSAGE"))
                .thenReturn(new RecipientApi.RecipientResult(
                        "student@example.com",
                        "EMAIL",
                        false,
                        "Not allowed"
                ));

        assertThrows(
                IllegalArgumentException.class,
                () -> messageService.send(request, "counsellor")
        );

        verifyNoInteractions(
                emailAdapter,
                messageLogService,
                auditApi
        );
    }

    @Test
    void shouldRecordFailedMessageWhenEmailDeliveryFails() {

        when(recipientApi.resolve(
                "ENQ-1042", "COUNSELLOR_MESSAGE"))
                .thenReturn(new RecipientApi.RecipientResult(
                        "student@example.com",
                        "EMAIL",
                        true,
                        "Allowed"
                ));

        when(messageLogService.createCounsellorMessage(
                anyString(), anyString(), anyString(), anyString()))
                .thenReturn(messageLog);

        doThrow(new RuntimeException("SMTP unavailable"))
                .when(emailAdapter)
                .sendEmail(anyString(), anyString(), anyString());

        when(messageLogService.updateMessageStatus(
                1L, "FAILED", "Email delivery failed"))
                .thenAnswer(invocation -> {
                    messageLog.setStatus("FAILED");
                    messageLog.setErrorMessage(
                            "Email delivery failed");
                    return messageLog;
                });

        var response = messageService.send(request, "counsellor");

        assertEquals("FAILED", response.status());
        assertEquals(
                "Email delivery failed",
                response.errorMessage());

        verify(auditApi).log(
                eq("counsellor"),
                eq("COUNSELLOR_MESSAGE_SEND"),
                eq("MESSAGE"),
                eq("ENQ-1042"),
                contains("FAILED")
        );
    }

    @Test
    void shouldRetryFailedMessage() {

        messageLog.setStatus("FAILED");

        when(messageLogRepository.findById(1L))
                .thenReturn(Optional.of(messageLog));

        when(recipientApi.resolve(
                "ENQ-1042", "COUNSELLOR_MESSAGE"))
                .thenReturn(new RecipientApi.RecipientResult(
                        "student@example.com",
                        "EMAIL",
                        true,
                        "Allowed"
                ));

        when(messageLogRepository.save(any(MessageLog.class)))
                .thenReturn(messageLog);

        when(messageLogService.updateMessageStatus(
                1L, "SENT", null))
                .thenAnswer(invocation -> {
                    messageLog.setStatus("SENT");
                    return messageLog;
                });

        var response = messageService.retry(1L, "counsellor");

        assertEquals("SENT", response.status());

        verify(emailAdapter).sendEmail(
                "student@example.com",
                "Application Follow-up",
                "Please provide your missing documents."
        );

        verify(auditApi).log(
                eq("counsellor"),
                eq("COUNSELLOR_MESSAGE_RETRY"),
                eq("MESSAGE"),
                eq("ENQ-1042"),
                contains("SENT")
        );
    }

    @Test
    void shouldRejectRetryForNonFailedMessage() {

        messageLog.setStatus("SENT");

        when(messageLogRepository.findById(1L))
                .thenReturn(Optional.of(messageLog));

        assertThrows(
                IllegalArgumentException.class,
                () -> messageService.retry(1L, "counsellor")
        );

        verifyNoInteractions(emailAdapter, auditApi);
    }

    @Test
    void shouldThrowExceptionWhenMessageDoesNotExist() {

        when(messageLogRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> messageService.retry(99L, "counsellor")
        );

        verifyNoInteractions(emailAdapter, auditApi);
    }
}
