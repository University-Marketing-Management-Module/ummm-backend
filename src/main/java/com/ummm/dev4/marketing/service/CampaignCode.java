package com.ummm.dev4.marketing.service;

import java.util.Locale;
import java.util.regex.Pattern;

// The campaign tracking code used in the ?cmp= link, for example
// https://portal.example/enquiry?cmp=OPEN-DAY-2027
//
// Format: 3 to 30 characters, only A-Z, 0-9 and "-", and it must start and end with
// a letter or digit. Links may arrive in lower case, so the code is trimmed and
// converted to upper case before it is checked or stored.
public final class CampaignCode {

    private static final int MAX_BASE_LENGTH = 24;

    private static final Pattern FORMAT = Pattern.compile("^[A-Z0-9][A-Z0-9-]{1,28}[A-Z0-9]$");

    private CampaignCode() {
    }

    // Returns the clean (trimmed, upper case) code, or null if the format is wrong.
    public static String normalize(String raw) {
        if (raw == null) {
            return null;
        }
        String code = raw.trim().toUpperCase(Locale.ROOT);
        return FORMAT.matcher(code).matches() ? code : null;
    }

    // Builds a code from a campaign name, for example "Open Day 2027!" gives "OPEN-DAY-2027".
    // Everything that is not a letter or digit becomes "-". The result has at most 24
    // characters, so the service can add a suffix like "-2" if the code is already used.
    // A name with no usable characters gives "CMP".
    public static String fromName(String name) {
        String slug = name == null ? "" : name.trim().toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.length() > MAX_BASE_LENGTH) {
            slug = slug.substring(0, MAX_BASE_LENGTH).replaceAll("-+$", "");
        }
        if (slug.isEmpty()) {
            return "CMP";
        }
        return slug.length() < 3 ? "CMP-" + slug : slug;
    }

    // True if the text is a valid campaign code after cleaning.
    public static boolean isValid(String raw) {
        return normalize(raw) != null;
    }
}