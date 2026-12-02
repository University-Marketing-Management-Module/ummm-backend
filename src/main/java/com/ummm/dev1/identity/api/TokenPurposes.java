package com.ummm.dev1.identity.api;

/** Agreed purpose names for OTP and link tokens. Add a name here by pull request, never use a free-text string. */
public final class TokenPurposes {
    public static final String ENQUIRY_SUBMIT = "ENQUIRY_SUBMIT";
    public static final String ENQUIRY_STATUS = "ENQUIRY_STATUS";
    public static final String START_APPLICATION = "START_APPLICATION";
    public static final String PASSWORD_RESET = "PASSWORD_RESET";
    public static final String CHANGE_PASSWORD = "CHANGE_PASSWORD";
    public static final String APPLICATION_LINK = "APPLICATION_LINK";
    private TokenPurposes() {}
}