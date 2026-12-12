package com.ummm.dev4.application.dto;

import jakarta.validation.constraints.Size;

// The personal and course details an applicant fills in (FR-APP-05).
// Every field is optional so a partly filled form can be saved as a draft.
public record ApplicationDetailsRequest(

        @Size(max = 500, message = "Address is too long")
        String address,

        @Size(max = 100, message = "Country is too long")
        String country,

        @Size(max = 100, message = "Branch is too long")
        String branch,

        @Size(max = 100, message = "Programme is too long")
        String programme,

        @Size(max = 100, message = "Intake is too long")
        String intake,

        @Size(max = 50, message = "Study mode is too long")
        String studyMode

) {
}