package com.ummm.dev5.registration.dto;

import java.time.Instant;

/** What the screen needs to show or hide the IIT warning banner. CFG-04. */
public record IitStatusResponse(boolean showBanner, Instant lastFailureAt, String reason) {}