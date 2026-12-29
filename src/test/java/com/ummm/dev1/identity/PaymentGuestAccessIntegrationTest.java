package com.ummm.dev1.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Payment status and option are reachable without a login (the payment module checks the token itself); everything else stays protected.
 * 400 means security let the request through, 401 means it was blocked. Needs PostgreSQL running. Owner: Dev1.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PaymentGuestAccessIntegrationTest {
    @Autowired MockMvc mvc;

    @Test void paymentStatusIsReachableWithoutLogin() throws Exception {
        mvc.perform(get("/api/v1/applications/abc/payment")).andExpect(status().isBadRequest());
    }

    @Test void choosingAPaymentOptionIsReachableWithoutLogin() throws Exception {
        mvc.perform(post("/api/v1/applications/1/payment/option").contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest());
    }

    @Test void theWebhookIsStillPublicBecauseTheProviderCallsIt() throws Exception {
        mvc.perform(post("/api/v1/payments/webhook").contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest());
    }

    @Test void otherPaymentPathsStayProtected() throws Exception {
        mvc.perform(delete("/api/v1/applications/1/payment")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/applications/1/payment/extra")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/v1/applications/1/payment/option").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }
}