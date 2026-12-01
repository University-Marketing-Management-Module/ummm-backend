package com.ummm.dev5.routing.service;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Name of the logged-in staff user for audit rows. "system" while there is no login yet. */
final class CurrentActor {
    private CurrentActor() {}

    static String name() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !a.isAuthenticated() || a instanceof AnonymousAuthenticationToken) {
            return "system";
        }
        return a.getName();
    }
}