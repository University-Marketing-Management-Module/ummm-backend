package com.ummm.dev4.marketing.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// Tests the ?cmp= campaign code format.
class CampaignCodeTest {

    // Lower case links and spaces are cleaned.
    @Test
    void cleansTrimsAndUpperCases() {
        assertEquals("OPEN-DAY-2027", CampaignCode.normalize("  open-day-2027 "));
        assertEquals("SAMPLE-CMP", CampaignCode.normalize("SAMPLE-CMP"));
    }

    // 3 and 30 characters are the limits.
    @Test
    void checksLength() {
        assertEquals("ABC", CampaignCode.normalize("abc"));
        assertNull(CampaignCode.normalize("AB"));
        assertNotNull(CampaignCode.normalize("A".repeat(30)));
        assertNull(CampaignCode.normalize("A".repeat(31)));
    }

    // Only letters, digits and "-" are allowed, and not at the start or end.
    @Test
    void checksCharacters() {
        assertNull(CampaignCode.normalize("-ABC"));
        assertNull(CampaignCode.normalize("ABC-"));
        assertNull(CampaignCode.normalize("AB C"));
        assertNull(CampaignCode.normalize("AB_C"));
        assertNull(CampaignCode.normalize("AB&C"));
    }

    // A code is generated from a name; the result is always a valid code.
    @Test
    void generatesCodeFromName() {
        assertEquals("OPEN-DAY-2027", CampaignCode.fromName("Open Day 2027!"));
        assertEquals("FB-AD-01", CampaignCode.fromName("  fb  ad / 01 "));
        assertEquals("CMP", CampaignCode.fromName("!!!"));
        assertEquals("CMP", CampaignCode.fromName(null));
        assertEquals("CMP-A", CampaignCode.fromName("a"));
        String longName = CampaignCode.fromName("An extremely long campaign name that goes on and on");
        assertTrue(longName.length() <= 24);
        assertTrue(CampaignCode.isValid(longName));
        assertFalse(longName.endsWith("-"));
    }


    // Missing or blank input is invalid.
    @Test
    void rejectsNullAndBlank() {
        assertNull(CampaignCode.normalize(null));
        assertNull(CampaignCode.normalize(""));
        assertNull(CampaignCode.normalize("   "));
        assertFalse(CampaignCode.isValid(null));
        assertTrue(CampaignCode.isValid("cmp-1"));
    }
}