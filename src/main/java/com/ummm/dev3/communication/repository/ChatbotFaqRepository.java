package com.ummm.dev3.communication.repository;

import com.ummm.dev3.communication.entity.ChatbotFaq;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatbotFaqRepository extends JpaRepository<ChatbotFaq, Long> {

    List<ChatbotFaq> findByActiveTrueOrderById();
}
