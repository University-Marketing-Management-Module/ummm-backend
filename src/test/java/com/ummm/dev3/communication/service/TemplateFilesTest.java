package com.ummm.dev3.communication.service;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every real email template must start with its subject, or the subject is lost. */
class TemplateFilesTest {

    @Test
    void emailTemplatesStartWithSubject() throws IOException {
        for (Resource file : new PathMatchingResourcePatternResolver()
                .getResources("classpath:templates/*-email.txt")) {
            String text = new String(file.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(text.startsWith("Subject: "), file.getFilename());
        }
    }
}
