package com.ummm.dev2.enquiry.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for canonical phone normalization across enquiry storage and OTP checks. */
class PhoneNormalizerTest {

    @Test
    void ENQ01_normalizesSriLankanAndInternationalPhoneFormats() {
        assertEquals("+94771234567", PhoneNormalizer.normalize("0771234567"));
        assertEquals("+94771234567", PhoneNormalizer.normalize("077 123-4567"));
        assertEquals("+94771234567", PhoneNormalizer.normalize("94771234567"));
        assertEquals("+94771234567", PhoneNormalizer.normalize("0094771234567"));
        assertEquals("+94771234567", PhoneNormalizer.normalize("771234567"));
        assertEquals("+94771234567", PhoneNormalizer.normalize("+94 (77) 123 4567"));
        assertEquals("+447700900123", PhoneNormalizer.normalize("+44 7700 900123"));
        assertEquals("", PhoneNormalizer.normalize("  "));
        assertEquals("", PhoneNormalizer.normalize(null));
    }

    @Test
    void ENQ02_samePhoneMatchesLocalAndInternationalRepresentations() {
        assertTrue(PhoneNormalizer.samePhone("0771234567", "+94771234567"));
        assertTrue(PhoneNormalizer.samePhone("0094 77 123 4567", "077-123-4567"));
        assertFalse(PhoneNormalizer.samePhone("0771234567", "0779999999"));
        assertFalse(PhoneNormalizer.samePhone("", "+94771234567"));
    }
}
