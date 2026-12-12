package com.ummm.dev3.communication.service;

import com.ummm.dev3.communication.entity.MessageLog;
import com.ummm.dev3.communication.repository.MessageLogRepository;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Service
public class MessageLogService {

    private final MessageLogRepository messageLogRepository;

    public MessageLogService(MessageLogRepository messageLogRepository) {
        this.messageLogRepository = messageLogRepository;
    }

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

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        log.setCreatedAt(now);

        if ("SENT".equalsIgnoreCase(status)) {
            log.setSentAt(now);
        }

        messageLogRepository.save(log);
    }
}