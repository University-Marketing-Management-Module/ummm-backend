package com.ummm.dev5.routing.service;

import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev4.application.api.ApplicationApi;
import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.dto.RejectionResponse;
import com.ummm.dev5.routing.entity.Rejection;
import com.ummm.dev5.routing.enums.RejectionEntityType;
import com.ummm.dev5.routing.repository.RejectionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Rejects an enquiry or application. There is deliberately no cancel method. RTE-09, RTE-10, APP-18. */
@Service
public class RejectionService {

    private static final String REJECTED = "REJECTED";

    private final RejectionRepository rejections;
    private final EnquiryApi enquiries;         // Dev2's module
    private final ApplicationApi applications;  // Dev4's module
    private final AuditApi audit;

    public RejectionService(RejectionRepository rejections, EnquiryApi enquiries,
                            ApplicationApi applications, AuditApi audit) {
        this.rejections = rejections;
        this.enquiries = enquiries;
        this.applications = applications;
        this.audit = audit;
    }

    /** Saves the rejection, audits it, then updates the status. */
    @Transactional   // if a step throws, the database changes are rolled back
    public RejectionResponse reject(RejectionEntityType type, String refNo, String reason) {
        if (type == null || refNo == null || refNo.isBlank() || reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("entityType, refNo and reason are required");   // 400
        }
        String ref = refNo.trim();
        String why = reason.trim();

        // The same record cannot be rejected twice
        if (rejections.existsByRefNoAndEntityType(ref, type)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ref + " is already rejected");   // 409
        }

        // For an application we need its id. Dev4 returns 404 if it does not exist.
        Long applicationId = type == RejectionEntityType.APPLICATION
                ? applications.byRefNo(ref).id()
                : null;

        String actor = CurrentActor.name();   // logged-in staff member
        Rejection saved = rejections.save(new Rejection(ref, type, why, actor));

        String action = type == RejectionEntityType.ENQUIRY
                ? AuditAction.ENQUIRY_REJECTED
                : AuditAction.APPLICATION_REJECTED;
        audit.log(actor, action, type.name(), ref, "reason=" + why);

        // Tell the owning module to change its status
        if (type == RejectionEntityType.ENQUIRY) {
            enquiries.updateStatus(ref, REJECTED);
        } else {
            applications.updateStatus(applicationId, REJECTED);
        }

        return RejectionResponse.from(saved);
    }
}