
package com.ummm.dev3.communication.service;

import com.ummm.dev3.communication.entity.MessageLog;
import com.ummm.dev3.communication.repository.MessageLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/**
 * Manages message delivery history.
 * Called by NotificationSender and MessageService.
 * Covers FR-COM-03.
 */
@Service
public class MessageLogService {

    private final MessageLogRepository messageLogRepository;

    public MessageLogService(MessageLogRepository messageLogRepository) {
        this.messageLogRepository = messageLogRepository;
    }

    /**
     * Saves a notification delivery log.
     * Called by NotificationSender.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveMessageLog(
            String messageId,
            String recipient,
            String channel,
            String templateCode,
            String status,
            String errorMessage) {

        MessageLog log = new MessageLog();

        log.setMessageId(messageId);
        log.setRecipient(recipient);
        log.setChannel(channel);
        log.setTemplateCode(templateCode);
        log.setStatus(status);
        log.setErrorMessage(errorMessage);
        log.setCreatedAt(OffsetDateTime.now(ZoneOffset.UTC));

        if ("SENT".equalsIgnoreCase(status)) {
            log.setSentAt(OffsetDateTime.now(ZoneOffset.UTC));
        }

        messageLogRepository.save(log);
    }

    /**
     * Creates a pending counsellor email record before delivery.
     * Called by MessageService.
     * Covers FR-COM-03.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public MessageLog createCounsellorMessage(
            String referenceNumber,
            String recipient,
            String subject,
            String messageBody) {

        MessageLog log = new MessageLog();

        log.setMessageId("MSG-" + UUID.randomUUID());
        log.setReferenceNumber(referenceNumber);
        log.setRecipient(recipient);
        log.setChannel("EMAIL");
        log.setTemplateCode("COUNSELLOR_MESSAGE");
        log.setSubject(subject);
        log.setMessageBody(messageBody);
        log.setStatus("PENDING");
        log.setCreatedAt(OffsetDateTime.now(ZoneOffset.UTC));

        return messageLogRepository.save(log);
    }

    /**
     * Updates the delivery status of an existing message.
     * Called after email delivery or retry.
     * Covers FR-COM-03.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public MessageLog updateMessageStatus(
            Long id,
            String status,
            String errorMessage) {

        MessageLog log = messageLogRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Message not found: " + id));

        log.setStatus(status);
        log.setErrorMessage(errorMessage);

        if ("SENT".equalsIgnoreCase(status)) {
            log.setSentAt(OffsetDateTime.now(ZoneOffset.UTC));
        }

        return messageLogRepository.save(log);
    }
}
