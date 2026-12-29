package com.ummm.dev3.communication.entity;

import jakarta.persistence.*;

/** One FAQ answer. keywords is a comma separated list. */
@Entity
@Table(name = "chatbot_faq")
public class ChatbotFaq {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String answer;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String keywords;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    public ChatbotFaq() {
    }

    public ChatbotFaq(String keywords, String answer) {
        this.keywords = keywords;
        this.answer = answer;
    }

    public String getAnswer() { return answer; }
    public String getKeywords() { return keywords; }
}
