
package com.ummm.dev4.application.dto;

// Holds existing enquiry details used to pre-fill an application.
public record ApplicationPrefillResponse(

        // Identifies the original enquiry.
        String refNo,

        // Applicant's name details.
        String title,
        String firstName,
        String middleName,
        String lastName,

        // Applicant's age group.
        String ageGroup,

        // Applicant's contact details.
        String email,
        String phone,

        // Guardian details, when applicable.
        String guardianName,
        String guardianContact,

        // Enquiry and programme details.
        String referralSource,
        String preferredProgramme,
        String preferredContactMethod,
        String helpMessage,

        // Existing consent information.
        boolean marketingConsent,
        boolean guardianConsent

) {
}
