package com.ummm.dev3.communication.service;

import com.ummm.dev3.communication.dto.ChatReply;
import com.ummm.dev3.communication.dto.ChatSessionDto;
import com.ummm.dev3.communication.entity.ChatbotConversation;
import com.ummm.dev3.communication.entity.ChatbotFaq;
import com.ummm.dev3.communication.repository.ChatbotConversationRepository;
import com.ummm.dev3.communication.repository.ChatbotFaqRepository;
import com.ummm.shared.response.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Keyword FAQ bot with handover to a counsellor. Called by ChatbotController (FR-COM-08, 09). */
@Service
public class ChatbotService {

    static final int MAX_ENTRIES = 100;
    static final String GREETING = "Hello! Ask me about courses, fees, entry requirements or your enquiry status. "
            + "Please do not type ID numbers or medical details.";
    static final String HANDOVER = "I will pass this to a counsellor. Please give your enquiry reference number, "
            + "or use Start Enquiry so that we can contact you.";

    private static final List<String> PERSON_WORDS = List.of(
            "talk to", "talk with", "speak to", "speak with", "human", "real person", "agent",
            "counsellor", "counselor");
    private static final Pattern REF_NO = Pattern.compile("\\bENQ-\\d+\\b", Pattern.CASE_INSENSITIVE);

    private final ChatbotConversationRepository conversations;
    private final ChatbotFaqRepository faqs;

    public ChatbotService(ChatbotConversationRepository conversations, ChatbotFaqRepository faqs) {
        this.conversations = conversations;
        this.faqs = faqs;
    }

    @Transactional
    public ChatReply start() {
        ChatbotConversation conversation = new ChatbotConversation();
        conversation.add("BOT", GREETING);
        conversations.save(conversation);
        return new ChatReply(conversation.getSessionId(), GREETING, false);
    }

    @Transactional
    public ChatReply reply(String sessionId, String text, String refNo) {
        ChatbotConversation conversation = conversations.findBySessionId(sessionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chat session not found"));
        if (conversation.getMessages().size() >= MAX_ENTRIES) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This chat is full. Please start a new one.");
        }
        conversation.add("VISITOR", text);

        Matcher matcher = REF_NO.matcher(text);
        boolean gaveRefNo = false;
        if (refNo != null && refNo.matches("[A-Za-z0-9-]{1,40}")) {
            conversation.setRefNo(refNo.toUpperCase(Locale.ROOT));
            gaveRefNo = true;
        } else if (matcher.find()) {
            conversation.setRefNo(matcher.group().toUpperCase(Locale.ROOT));
            gaveRefNo = true;
        }

        String normal = normalise(text);
        String answer;
        if (PERSON_WORDS.stream().anyMatch(w -> normal.contains(" " + w + " "))) {
            conversation.handOver("Visitor asked for a person");
            answer = HANDOVER;
        } else {
            answer = bestAnswer(normal);
            if (answer == null && conversation.isHandoverRequested()) {
                answer = gaveRefNo
                        ? "Thank you. A counsellor will follow up on that reference number."
                        : "A counsellor will follow up. You can add your reference number here.";
            } else if (answer == null) {
                String shortText = text.length() > 200 ? text.substring(0, 200) : text;
                conversation.handOver("No FAQ answer for: " + shortText);
                answer = HANDOVER;
            }
        }
        conversation.add("BOT", answer);
        conversations.save(conversation);
        return new ChatReply(sessionId, answer, conversation.isHandoverRequested());
    }

    @Transactional(readOnly = true)
    public PageResponse<ChatSessionDto> list(Boolean handedOver, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "lastMessageAt"));
        Page<ChatbotConversation> result = handedOver == null
                ? conversations.findAll(pageable)
                : conversations.findByHandoverRequested(handedOver, pageable);
        List<ChatSessionDto> items = result.getContent().stream()
                .map(c -> new ChatSessionDto(c.getSessionId(), c.getRefNo(), c.getStatus(),
                        c.getHandoverReason(), c.getStartedAt(), c.getLastMessageAt(), c.getMessages()))
                .toList();
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements());
    }

    private String bestAnswer(String normal) {
        String best = null;
        int bestScore = 0;
        for (ChatbotFaq faq : faqs.findByActiveTrueOrderById()) {
            int score = 0;
            for (String keyword : faq.getKeywords().split(",")) {
                String phrase = normalise(keyword);
                if (!phrase.isBlank() && normal.contains(phrase)) {
                    score += phrase.trim().split(" ").length;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = faq.getAnswer();
            }
        }
        return best;
    }

    /** Lower case words separated and surrounded by single spaces. */
    private static String normalise(String text) {
        return " " + text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim() + " ";
    }
}
