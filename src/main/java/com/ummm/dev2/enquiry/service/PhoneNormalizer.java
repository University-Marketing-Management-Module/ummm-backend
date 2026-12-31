package com.ummm.dev2.enquiry.service;

/**
 * Canonical phone number normalizer for the enquiry module.
 * Purpose: ensures local Sri Lankan formats (0771234567, 94771234567, 0094771234567) and international formats
 * normalize to one canonical E.164-like string (+94771234567) for storage, duplicate checks, flags, and OTP matching.
 * Callers: EnquiryService, DuplicateCheckService, EnquiryStatusService, EnquiryApiImpl. FR-ENQ-01, FR-ENQ-02, FR-ENQ-04.
 */
public final class PhoneNormalizer {

    private PhoneNormalizer() {}

    /**
     * Normalizes a raw phone string to canonical format (e.g. "077 123-4567" -> "+94771234567").
     * Returns empty string when input is null or blank.
     */
    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return "";
        }

        boolean hasLeadingPlus = trimmed.startsWith("+");
        String digits = trimmed.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return trimmed;
        }

        if (!hasLeadingPlus && digits.startsWith("00") && digits.length() > 4) {
            return "+" + digits.substring(2);
        }
        if (!hasLeadingPlus && digits.length() == 10 && digits.startsWith("0")) {
            return "+94" + digits.substring(1);
        }
        if (!hasLeadingPlus && digits.length() == 11 && digits.startsWith("94")) {
            return "+" + digits;
        }
        if (!hasLeadingPlus && digits.length() == 9 && digits.startsWith("7")) {
            return "+94" + digits;
        }
        return hasLeadingPlus ? "+" + digits : digits;
    }

    /**
     * Returns true when two phone strings represent the same canonical phone number.
     */
    public static boolean samePhone(String first, String second) {
        String a = normalize(first);
        String b = normalize(second);
        return !a.isEmpty() && a.equals(b);
    }
}
