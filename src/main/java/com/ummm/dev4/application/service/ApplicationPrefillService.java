package com.ummm.dev4.application.service;

import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev4.application.dto.ApplicationPrefillResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

// Builds the application prefill from the enquiry (FR-APP-02).
@Service
public class ApplicationPrefillService {

    private final EnquiryApi enquiryApi;

    public ApplicationPrefillService(EnquiryApi enquiryApi) {
        this.enquiryApi = enquiryApi;
    }

    // Reads the enquiry through DEV02's public API and maps it to the prefill.
    public ApplicationPrefillResponse prefill(String refNo) {

        EnquiryApi.EnquiryDto enquiry = enquiryApi.get(refNo);
        if (enquiry == null) {
            throw notFound();
        }

        EnquiryApi.ContactDto contact = enquiryApi.contact(refNo);
        if (contact == null) {
            throw notFound();
        }

        return new ApplicationPrefillResponse(
                enquiry.refNo(),
                enquiry.title(),
                enquiry.firstName(),
                enquiry.middleName(),
                enquiry.lastName(),
                enquiry.ageGroup(),
                contact.email(),
                contact.phone(),
                contact.guardianName(),
                contact.guardianContact(),
                enquiry.source(),
                enquiry.programme(),
                contact.preferredContactMethod(),
                enquiry.helpMessage(),
                contact.marketingConsent(),
                contact.guardianConsent()
        );
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Enquiry not found.");
    }
}