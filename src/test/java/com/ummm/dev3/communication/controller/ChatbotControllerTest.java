package com.ummm.dev3.communication.controller;

import com.ummm.dev3.communication.service.ChatbotService;
import com.ummm.shared.config.SecurityConfig;
import com.ummm.shared.security.RequirePermissionAspect;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatbotController.class)
@Import({SecurityConfig.class, RequirePermissionAspect.class})
@ImportAutoConfiguration(AopAutoConfiguration.class)
class ChatbotControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private ChatbotService service;

    @Test
    void anyoneCanStartAChat() throws Exception {
        mvc.perform(post("/api/v1/chatbot/sessions")).andExpect(status().isCreated());
    }

    @Test
    void anonymousCannotReadChats() throws Exception {
        mvc.perform(get("/api/v1/chatbot/sessions")).andExpect(status().is4xxClientError());
    }

    @Test
    @WithMockUser(authorities = "PERM_CHAT_REVIEW")
    void reviewerCanReadChats() throws Exception {
        mvc.perform(get("/api/v1/chatbot/sessions")).andExpect(status().isOk());
    }
}
