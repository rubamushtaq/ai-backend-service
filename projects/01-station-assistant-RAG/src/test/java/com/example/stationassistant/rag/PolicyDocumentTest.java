package com.example.stationassistant.rag;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks that the procedures manual is on the classpath, without calling Gemini. */
class PolicyDocumentTest {

    @Test
    void manualContainsCertificateSection() throws IOException {
        String text = new ClassPathResource("policies/station-procedures.txt")
                .getContentAsString(StandardCharsets.UTF_8);
        assertTrue(text.contains("Certificate renewal"));
    }
}
