package com.ummm.dev3.communication.service;

import com.ummm.dev3.communication.dto.ChatReply;
import com.ummm.dev3.communication.entity.ChatbotConversation;
import com.ummm.dev3.communication.entity.ChatbotFaq;
import com.ummm.dev3.communication.repository.ChatbotConversationRepository;
import com.ummm.dev3.communication.repository.ChatbotFaqRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** FAQ answers, unknown questions and handover. */
class ChatbotServiceTest {

    private final ChatbotConversationRepository conversations = mock(ChatbotConversationRepository.class);
    private final ChatbotFaqRepository faqs = mock(ChatbotFaqRepository.class);
    private final ChatbotService service = new ChatbotService(conversations, faqs);
    private final ChatbotConversation conversation = new ChatbotConversation();

    @BeforeEach
    void setUp() {
        when(conversations.findBySessionId("s")).thenReturn(Optional.of(conversation));
        when(faqs.findByActiveTrueOrderById()).thenReturn(List.of(new ChatbotFaq("fee,fees", "Fee answer")));
    }

    @Test
    void answersFromFaq() {
        ChatReply reply = service.reply("s", "What are the fees?", null);
        assertEquals("Fee answer", reply.reply());
        assertFalse(reply.handedOver());
    }

    @Test
    void unknownQuestionHandsOverWithReason() {
        assertTrue(service.reply("s", "Is there parking?", null).handedOver());
        assertEquals("No FAQ answer for: Is there parking?", conversation.getHandoverReason());
    }

    @Test
    void askingForAPersonHandsOverAndKeepsReference() {
        assertTrue(service.reply("s", "I want to speak to someone about ENQ-1042", null).handedOver());
        assertEquals("ENQ-1042", conversation.getRefNo());
        assertEquals("Visitor asked for a person", conversation.getHandoverReason());
    }
}
