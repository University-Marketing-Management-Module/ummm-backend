package com.ummm.dev2.enquiry.api;
import java.util.*;
import java.time.Instant;
import com.ummm.shared.response.PageResponse;

/** Owner: Dev2 (enquiry). Cross-module contract - see docs/API_CONTRACT.md. Other modules may use ONLY this package. Stub: replace with real behaviour in *ApiImpl. */
public interface EnquiryApi {
    record EnquiryDto(String refNo, String status, String entryPath, String programme, String source, String title, String firstName, String middleName, String lastName, String ageGroup, String helpMessage) {}
    record ContactDto(String email, String phone, String preferredContactMethod, String guardianName, String guardianContact, boolean contactConsent, boolean marketingConsent, boolean guardianConsent) {}
    EnquiryDto get(String refNo);
    ContactDto contact(String refNo);
    PageResponse<EnquiryDto> search(Map<String,String> filter, int page, int size);
    /** Staff-entered (walk-in, phone, event). Returns refNo. */ String createByStaff(Map<String,Object> request);
    void updateStatus(String refNo, String status);
    Map<String,Long> statistics(String groupBy);
}
