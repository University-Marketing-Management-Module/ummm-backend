package com.ummm.dev1.identity.service;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Who is making the current request, for audit rows. The token subject is the account id. "system" when nobody is signed in. Owner: Dev1. */
final class CurrentAccount {
    private CurrentAccount() {}

    static String actor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) return "system";
        return auth.getName();
    }
}