package com.ummm.dev2.catalog.service;

import com.ummm.dev2.catalog.api.CourseApi;
import com.ummm.dev2.catalog.dto.CourseDetailDto;
import com.ummm.dev2.catalog.dto.CourseDocumentDto;
import com.ummm.dev2.catalog.dto.CourseFeeDto;
import com.ummm.dev2.catalog.dto.CourseIntakeDto;
import com.ummm.dev2.catalog.dto.PaymentStructureDto;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Live implementation of {@link CourseApi} backed by {@link IitClient} (no permanent copy of IIT data).
 * Purpose: supplies live course, document, fee, payment-structure, and intake data to other modules via the stable CourseApi contract.
 * Callers: Dev3 (leads/offers), Dev4 (applications/payments), Dev5 (routing/course config). FR-CFG-01, FR-APP-07, FR-PAY-04.
 */
@Service
public class CourseApiImpl implements CourseApi {

    private final IitClient iitClient;

    /**
     * Constructs CourseApiImpl with the configured IIT client.
     * Callers: Spring dependency injection and unit tests. FR-CFG-01.
     */
    public CourseApiImpl(IitClient iitClient) {
        this.iitClient = iitClient;
    }

    /**
     * Fetches one live programme summary by ID.
     * Callers: Dev3, Dev4, Dev5 via {@link CourseApi}. FR-CFG-01, FR-PORT-02.
     */
    @Override
    public CourseDto getCourse(String id) {
        CourseDetailDto detail = iitClient.getCourse(id);
        return new CourseDto(detail.id(), detail.name());
    }

    /**
     * Fetches mandatory and optional document definitions for a programme.
     * Callers: Dev4 (application document checklist) via {@link CourseApi}. FR-APP-07.
     */
    @Override
    public List<Map<String, Object>> documents(String id) {
        return iitClient.getDocuments(id).stream()
                .map(CourseApiImpl::toDocumentMap)
                .toList();
    }

    /**
     * Fetches fee types and amounts for a programme.
     * Callers: Dev3 (offers), Dev4 (payments) via {@link CourseApi}. FR-PAY-04.
     */
    @Override
    public List<Map<String, Object>> fees(String id) {
        return iitClient.getFees(id).stream()
                .map(CourseApiImpl::toFeeMap)
                .toList();
    }

    /**
     * Fetches payment structure options for a programme.
     * Callers: Dev4 (payments) via {@link CourseApi}. FR-PAY-04.
     */
    @Override
    public List<Map<String, Object>> paymentStructures(String id) {
        return iitClient.getPaymentStructures(id).stream()
                .map(CourseApiImpl::toPaymentStructureMap)
                .toList();
    }

    /**
     * Fetches intake windows for a programme.
     * Callers: Dev4 (application details), Dev5 via {@link CourseApi}. FR-APP-07.
     */
    @Override
    public List<Map<String, Object>> intakes(String id) {
        return iitClient.getIntakes(id).stream()
                .map(CourseApiImpl::toIntakeMap)
                .toList();
    }

    private static Map<String, Object> toDocumentMap(CourseDocumentDto doc) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("code", doc.code());
        map.put("name", doc.name());
        map.put("mandatory", doc.mandatory());
        map.put("description", doc.description());
        return map;
    }

    private static Map<String, Object> toFeeMap(CourseFeeDto fee) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("feeType", fee.feeType());
        map.put("currency", fee.currency());
        map.put("amount", fee.amount());
        map.put("description", fee.description());
        return map;
    }

    private static Map<String, Object> toPaymentStructureMap(PaymentStructureDto structure) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", structure.id());
        map.put("name", structure.name());
        map.put("installments", structure.installments());
        map.put("scheduleSummary", structure.scheduleSummary());
        return map;
    }

    private static Map<String, Object> toIntakeMap(CourseIntakeDto intake) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", intake.id());
        map.put("label", intake.label());
        map.put("year", intake.year());
        map.put("startDate", intake.startDate());
        map.put("applicationDeadline", intake.applicationDeadline());
        map.put("open", intake.open());
        return map;
    }
}
