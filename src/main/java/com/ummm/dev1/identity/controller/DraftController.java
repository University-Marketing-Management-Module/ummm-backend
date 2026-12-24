package com.ummm.dev1.identity.controller;

import com.ummm.dev1.identity.api.DraftApi;
import com.ummm.dev1.identity.service.DraftAccessService;
import com.ummm.shared.config.ApiPaths;
import com.ummm.shared.permissions.Permissions;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * GET and PUT /api/v1/drafts/{refNo} (FR-APP-06). Public paths: the caller proves access with X-Link-Token or X-Otp-Token.
 * Staff with APPLICATION_REVIEW may read. A signed-in applicant will be allowed once applicant accounts are linked to reference numbers.
 * Owner: Dev1.
 */
@RestController
@RequestMapping(ApiPaths.BASE + "/drafts")
public class DraftController {
    private final DraftApi drafts;
    private final DraftAccessService access;

    public DraftController(DraftApi drafts, DraftAccessService access) {
        this.drafts = drafts;
        this.access = access;
    }

    /** The saved draft as JSON, or {} when nothing has been saved yet. */
    @GetMapping(value = "/{refNo}", produces = MediaType.APPLICATION_JSON_VALUE)
    public String get(@PathVariable String refNo,
                      @RequestHeader(value = "X-Link-Token", required = false) String linkToken,
                      @RequestHeader(value = "X-Otp-Token", required = false) String otpToken,
                      Authentication authentication) {
        if (!isReviewer(authentication)) access.requireGuestAccess(refNo, linkToken, otpToken);
        return drafts.get(refNo);
    }

    /** Saves or replaces the draft. The body must be a JSON object. A submitted application cannot be changed (409). */
    @PutMapping(value = "/{refNo}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void save(@PathVariable String refNo,
                     @RequestBody String json,
                     @RequestHeader(value = "X-Link-Token", required = false) String linkToken,
                     @RequestHeader(value = "X-Otp-Token", required = false) String otpToken) {
        access.requireGuestAccess(refNo, linkToken, otpToken);
        drafts.save(refNo, json);
    }

    private static boolean isReviewer(Authentication authentication) {
        String required = "PERM_" + Permissions.APPLICATION_REVIEW;
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> required.equals(authority.getAuthority()));
    }
}