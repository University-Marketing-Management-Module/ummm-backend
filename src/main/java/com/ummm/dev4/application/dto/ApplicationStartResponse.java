package com.ummm.dev4.application.dto;

// Defines the response returned after an application-start request.
public record ApplicationStartResponse(

        // Unique application ID from the database.
        Long applicationId,

        // Reference number of the original enquiry.
        String refNo,

        // Current application status.
        String status,

        // Current document verification status.
        String documentStatus,

        // Details from the enquiry, to prefill the application form.
        ApplicationPrefillResponse prefill

) {
}