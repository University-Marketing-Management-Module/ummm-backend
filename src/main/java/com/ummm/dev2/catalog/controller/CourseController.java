package com.ummm.dev2.catalog.controller;

import com.ummm.dev2.catalog.dto.CourseDetailDto;
import com.ummm.dev2.catalog.dto.CourseDocumentDto;
import com.ummm.dev2.catalog.dto.CourseFeeDto;
import com.ummm.dev2.catalog.dto.CourseIntakeDto;
import com.ummm.dev2.catalog.dto.PaymentStructureDto;
import com.ummm.dev2.catalog.service.IitClient;
import com.ummm.shared.config.ApiPaths;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Public REST controller exposing live IIT programme, document, fee, payment-structure, and intake data.
 * Purpose: serves the public portal and frontend catalog pages without storing a permanent copy of IIT data.
 * Callers: Public portal frontend (Dev2) and external REST consumers via /api/v1/courses/**. FR-PORT-01, FR-PORT-02, FR-APP-07, FR-PAY-04, FR-CFG-01.
 */
@RestController
@RequestMapping(ApiPaths.BASE + "/courses")
public class CourseController {

    private final IitClient iitClient;

    /**
     * Constructs CourseController with the live IIT client.
     * Callers: Spring MVC and controller tests. FR-CFG-01.
     */
    public CourseController(IitClient iitClient) {
        this.iitClient = iitClient;
    }

    /**
     * Searches live IIT programmes by optional keyword {@code q}.
     * Callers: Public portal programme search page. FR-PORT-01, FR-PORT-02.
     */
    @GetMapping
    public List<CourseDetailDto> search(@RequestParam(required = false) String q) {
        return iitClient.searchCourses(q);
    }

    /**
     * Returns live programme details for one course ID.
     * Callers: Public portal programme detail page. FR-PORT-02.
     */
    @GetMapping("/{id}")
    public CourseDetailDto getCourse(@PathVariable String id) {
        return iitClient.getCourse(id);
    }

    /**
     * Returns mandatory and optional document requirements for a programme.
     * Callers: Public portal programme detail page. FR-APP-07.
     */
    @GetMapping("/{id}/documents")
    public List<CourseDocumentDto> documents(@PathVariable String id) {
        return iitClient.getDocuments(id);
    }

    /**
     * Returns fee breakdown items for a programme.
     * Callers: Public portal programme detail page. FR-PAY-04.
     */
    @GetMapping("/{id}/fees")
    public List<CourseFeeDto> fees(@PathVariable String id) {
        return iitClient.getFees(id);
    }

    /**
     * Returns available payment structures for a programme.
     * Callers: Public portal programme detail page. FR-PAY-04.
     */
    @GetMapping("/{id}/payment-structures")
    public List<PaymentStructureDto> paymentStructures(@PathVariable String id) {
        return iitClient.getPaymentStructures(id);
    }

    /**
     * Returns available intakes for a programme.
     * Callers: Public portal programme detail page. FR-PORT-02, FR-APP-07.
     */
    @GetMapping("/{id}/intakes")
    public List<CourseIntakeDto> intakes(@PathVariable String id) {
        return iitClient.getIntakes(id);
    }
}
