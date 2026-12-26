
package com.ummm.dev3.communication.service;

import com.ummm.dev1.identity.api.RecipientApi;
import com.ummm.dev3.communication.dto.MessageRequest;
import com.ummm.dev3.communication.dto.MessageResponse;
import com.ummm.dev3.communication.entity.MessageLog;
import com.ummm.dev3.communication.repository.MessageLogRepository;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.shared.response.PageResponse;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;

@Service
public class MessageService {

    private static final String MESSAGE_TYPE = "COUNSELLOR_MESSAGE";

    private final MessageLogService messageLogService;
    private final MessageLogRepository messageLogRepository;
    private final EmailAdapter emailAdapter;
    private final RecipientApi recipientApi;
    private final AuditApi auditApi;

    public MessageService(
            MessageLogService messageLogService,
            MessageLogRepository messageLogRepository,
            EmailAdapter emailAdapter,
            RecipientApi recipientApi,
            AuditApi auditApi) {

        this.messageLogService = messageLogService;
        this.messageLogRepository = messageLogRepository;
        this.emailAdapter = emailAdapter;
        this.recipientApi = recipientApi;
        this.auditApi = auditApi;
    }

    /**
     * Sends a counsellor email to a student.
     * Called by MessageController.
     * Covers FR-COM-03.
     */
    public MessageResponse send(
            MessageRequest request,
            String actor) {

        RecipientApi.RecipientResult recipient =
                recipientApi.resolve(request.refNo(), MESSAGE_TYPE);

        if (recipient == null || !recipient.allowed()) {
            throw new IllegalArgumentException(
                    "Messaging is not allowed for this student.");
        }

        if (!"EMAIL".equalsIgnoreCase(recipient.channel())
                || recipient.to() == null
                || recipient.to().isBlank()) {

            throw new IllegalArgumentException(
                    "The resolved recipient does not support email.");
        }

        MessageLog log = messageLogService.createCounsellorMessage(
                request.refNo(),
                recipient.to(),
                request.subject(),
                request.messageBody());

        try {
            emailAdapter.sendEmail(
                    recipient.to(),
                    request.subject(),
                    request.messageBody());

            log = messageLogService.updateMessageStatus(
                    log.getId(), "SENT", null);

        } catch (RuntimeException exception) {

            log = messageLogService.updateMessageStatus(
                    log.getId(),
                    "FAILED",
                    "Email delivery failed");
        }

        auditApi.log(
                actor,
                "COUNSELLOR_MESSAGE_SEND",
                "MESSAGE",
                request.refNo(),
                "Message ID: " + log.getMessageId()
                        + ", Status: " + log.getStatus());

        return toResponse(log);
    }

    /**
     * Retrieves counsellor message history with optional filters.
     * Called by MessageController.
     * Covers FR-COM-03.
     */
    public PageResponse<MessageResponse> list(
            String status,
            String referenceNumber,
            int page,
            int size) {

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        PageRequest pageable = PageRequest.of(
                safePage,
                safeSize,
                Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<MessageLog> result;

        boolean hasStatus = status != null && !status.isBlank();
        boolean hasReference = referenceNumber != null
                && !referenceNumber.isBlank();

        if (hasStatus && hasReference) {
            result = messageLogRepository
                    .findByStatusIgnoreCaseAndReferenceNumberContainingIgnoreCase(
                            status, referenceNumber, pageable);

        } else if (hasStatus) {
            result = messageLogRepository
                    .findByStatusIgnoreCase(status, pageable);

        } else if (hasReference) {
            result = messageLogRepository
                    .findByReferenceNumberContainingIgnoreCase(
                            referenceNumber, pageable);

        } else {
            result = messageLogRepository.findAll(pageable);
        }

        return new PageResponse<>(
                result.getContent().stream()
                        .map(this::toResponse)
                        .toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements());
    }

    /**
     * Retries a failed counsellor email.
     * Called by MessageController.
     * Covers FR-COM-03.
     */
    public MessageResponse retry(Long id, String actor) {

        MessageLog log = messageLogRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Message not found."));

        if (!"FAILED".equalsIgnoreCase(log.getStatus())) {
            throw new IllegalArgumentException(
                    "Only failed messages can be retried.");
        }

        if (log.getReferenceNumber() == null
                || log.getReferenceNumber().isBlank()) {
            throw new IllegalArgumentException(
                    "Student reference number is missing.");
        }

        RecipientApi.RecipientResult recipient =
                recipientApi.resolve(
                        log.getReferenceNumber(), MESSAGE_TYPE);

        if (recipient == null || !recipient.allowed()) {
            throw new IllegalArgumentException(
                    "Messaging is not allowed for this student.");
        }

        if (!"EMAIL".equalsIgnoreCase(recipient.channel())
                || recipient.to() == null
                || recipient.to().isBlank()) {
            throw new IllegalArgumentException(
                    "The resolved recipient does not support email.");
        }

        log.setRecipient(recipient.to());
        log.setStatus("PENDING");
        log.setErrorMessage(null);
        log.setSentAt(null);

        log = messageLogRepository.save(log);

        try {
            emailAdapter.sendEmail(
                    log.getRecipient(),
                    log.getSubject(),
                    log.getMessageBody());

            log = messageLogService.updateMessageStatus(
                    log.getId(), "SENT", null);

        } catch (RuntimeException exception) {

            log = messageLogService.updateMessageStatus(
                    log.getId(),
                    "FAILED",
                    "Email delivery failed");
        }

        auditApi.log(
                actor,
                "COUNSELLOR_MESSAGE_RETRY",
                "MESSAGE",
                log.getReferenceNumber(),
                "Message ID: " + log.getMessageId()
                        + ", Status: " + log.getStatus());

        return toResponse(log);
    }

    /**
     * Converts a message entity into its API response.
     */
    private MessageResponse toResponse(MessageLog log) {

        return new MessageResponse(
                log.getId(),
                log.getMessageId(),
                log.getRecipient(),
                log.getSubject(),
                log.getChannel(),
                log.getStatus(),
                log.getErrorMessage(),
                log.getCreatedAt(),
                log.getSentAt());
    }
}
