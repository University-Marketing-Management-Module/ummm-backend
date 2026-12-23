package com.ummm.dev5.routing.service;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Name of the logged-in staff user for audit rows. SYSTEM is used for automatic actions and when nobody is logged in. */
final class CurrentActor {

    /** Actor name for actions done by the system itself (auto-assign, raised flags). Single definition for the module. */
    static final String SYSTEM = "system";

    private CurrentActor() {}

    static String name() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !a.isAuthenticated() || a instanceof AnonymousAuthenticationToken) {
            return SYSTEM;
        }
        return a.getName();
    }
}