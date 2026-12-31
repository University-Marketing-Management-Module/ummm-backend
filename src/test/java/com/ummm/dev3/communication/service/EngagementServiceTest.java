package com.ummm.dev3.communication.service;

import com.ummm.dev3.communication.repository.ChatbotConversationRepository;
import com.ummm.dev3.communication.repository.MessageLogRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class EngagementServiceTest {

    private final EngagementService service = new EngagementService(
            mock(MessageLogRepository.class), mock(ChatbotConversationRepository.class));

    @Test
    void emptyRangeHasZeroRate() {
        assertEquals(0, service.report(null, null).deliveryRate());
    }

    @Test
    void refusesReversedDates() {
        assertThrows(IllegalArgumentException.class,
                () -> service.report(LocalDate.of(2027, 1, 2), LocalDate.of(2027, 1, 1)));
    }
}
