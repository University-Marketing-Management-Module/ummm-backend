package com.ummm.dev1.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Guests (no login) must reach the application flow so the application module can check their otpToken or link token.
 * Each request fails in the controller layer on purpose: 400 or 415 means security let it through, 401 means it was blocked.
 * Needs PostgreSQL running. Owner: Dev1.
 */
@SpringBootTest
@AutoConfigureMockMvc
class GuestAccessIntegrationTest {
    @Autowired MockMvc mvc;

    @Test void applicationStartIsReachableWithoutLogin() throws Exception {
        mvc.perform(post("/api/v1/applications").contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest());
    }

    @Test void applicationSubmitIsReachableWithoutLogin() throws Exception {
        mvc.perform(post("/api/v1/applications/1/submit").contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest());
    }

    @Test void applicationEditIsReachableWithoutLogin() throws Exception {
        mvc.perform(put("/api/v1/applications/1").contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest());
    }

    @Test void applicationReadIsReachableWithoutLogin() throws Exception {
        mvc.perform(get("/api/v1/applications/abc")).andExpect(status().isBadRequest());
    }

    @Test void documentChecklistIsReachableWithoutLogin() throws Exception {
        mvc.perform(get("/api/v1/applications/abc/documents")).andExpect(status().isBadRequest());
    }

    @Test void documentUploadIsReachableWithoutLogin() throws Exception {
        mvc.perform(post("/api/v1/applications/1/documents").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test void documentReplaceIsReachableWithoutLogin() throws Exception {
        mvc.perform(put("/api/v1/documents/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test void documentDownloadIsReachableWithoutLogin() throws Exception {
        mvc.perform(get("/api/v1/documents/abc/file")).andExpect(status().isBadRequest());
    }

    @Test void documentVerificationStillNeedsALogin() throws Exception {
        mvc.perform(patch("/api/v1/documents/1/verification").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test void otherApplicationRequestsStayProtected() throws Exception {
        mvc.perform(delete("/api/v1/applications/1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/applications")).andExpect(status().isUnauthorized());
    }
}