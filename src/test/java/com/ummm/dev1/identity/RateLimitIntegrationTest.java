package com.ummm.dev1.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** The rate limit end to end through the real security chain, with a low limit of 3 per minute. Needs PostgreSQL running. Owner: Dev1. */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {"ummm.rate-limit.enabled=true", "ummm.rate-limit.auth-per-minute=3"})
class RateLimitIntegrationTest {
    @Autowired MockMvc mvc;

    private MockHttpServletRequestBuilder login(String ip) {
        return post("/api/v1/auth/login").with(request -> { request.setRemoteAddr(ip); return request; })
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"nobody@ummm.test\",\"password\":\"Wrong1234\"}");
    }

    private MockHttpServletRequestBuilder forgot(String ip) {
        return post("/api/v1/auth/forgot-password").with(request -> { request.setRemoteAddr(ip); return request; })
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"nobody@ummm.test\"}");
    }

    @Test void loginIsLimitedPerIpWithTheCommonErrorShape() throws Exception {
        for (int i = 0; i < 3; i++) mvc.perform(login("10.20.30.40")).andExpect(status().isUnauthorized());
        mvc.perform(login("10.20.30.40"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    @Test void anotherIpIsNotAffected() throws Exception {
        for (int i = 0; i < 4; i++) mvc.perform(login("10.20.30.41"));
        mvc.perform(login("10.20.30.42")).andExpect(status().isUnauthorized());
    }

    @Test void loginAndForgotPasswordShareOneCounter() throws Exception {
        mvc.perform(login("10.20.30.43")).andExpect(status().isUnauthorized());
        mvc.perform(login("10.20.30.43")).andExpect(status().isUnauthorized());
        mvc.perform(forgot("10.20.30.43")).andExpect(status().isNoContent());
        mvc.perform(login("10.20.30.43")).andExpect(status().isTooManyRequests());
    }
}