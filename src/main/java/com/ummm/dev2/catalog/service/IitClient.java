package com.ummm.dev2.catalog.service;

import com.ummm.dev2.catalog.dto.CourseDetailDto;
import com.ummm.dev2.catalog.dto.CourseDocumentDto;
import com.ummm.dev2.catalog.dto.CourseFeeDto;
import com.ummm.dev2.catalog.dto.CourseIntakeDto;
import com.ummm.dev2.catalog.dto.PaymentStructureDto;

import java.util.List;

/**
 * Single boundary interface for all outbound calls to the external IIT system.
 * Purpose: isolates IIT transport details so the WireMock mock can be swapped for the live IIT endpoint via config.
 * Callers: CourseController, CourseApiImpl. FR-CFG-01, FR-APP-07, FR-PAY-04, FR-PORT-01, FR-PORT-02.
 */
public interface IitClient {

    /** Searches live IIT programmes by optional keyword. Callers: CourseController. FR-PORT-01, FR-PORT-02. */
    List<CourseDetailDto> searchCourses(String query);

    /** Fetches live details for one programme by ID. Callers: CourseController, CourseApiImpl. FR-PORT-02. */
    CourseDetailDto getCourse(String id);

    /** Fetches mandatory and optional documents for a programme. Callers: CourseController, CourseApiImpl. FR-APP-07. */
    List<CourseDocumentDto> getDocuments(String id);

    /** Fetches fee breakdown items for a programme. Callers: CourseController, CourseApiImpl. FR-PAY-04. */
    List<CourseFeeDto> getFees(String id);

    /** Fetches available payment structures for a programme. Callers: CourseController, CourseApiImpl. FR-PAY-04. */
    List<PaymentStructureDto> getPaymentStructures(String id);

    /** Fetches available intakes for a programme. Callers: CourseController, CourseApiImpl. FR-PORT-02, FR-APP-07. */
    List<CourseIntakeDto> getIntakes(String id);
}
