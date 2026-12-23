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

    // True if the text is a valid campaign code after cleaning.
    public static boolean isValid(String raw) {
        return normalize(raw) != null;
    }
}