package com.ummm.dev1.identity.service;

/** One password rule for every endpoint that sets a password. Owner: Dev1. */
final class PasswordPolicy {
    static final int MIN_LENGTH = 8;

    private PasswordPolicy() {}

    /** Throws IllegalArgumentException (returned as 400 BAD_REQUEST) when the password is too weak. */
    static void check(String password) {
        if (password == null || password.length() < MIN_LENGTH) {
            throw new IllegalArgumentException("Password must be at least " + MIN_LENGTH + " characters");
        }
        boolean letter = password.chars().anyMatch(Character::isLetter);
        boolean digit = password.chars().anyMatch(Character::isDigit);
        if (!letter || !digit) {
            throw new IllegalArgumentException("Password must contain at least one letter and one digit");
        }
    }
}