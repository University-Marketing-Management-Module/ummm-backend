package com.ummm.dev2.enquiry.dto;

/**
 * Response returned when an enquirer triggers Start Application via refNo + OTP.
 * Callers: PortalController. FR-PORT-04, FR-RTE-08.
 */
public record StartApplicationResponse(
        String refNo,
        String applicationUrl
) {}
