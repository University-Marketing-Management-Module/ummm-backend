package com.ummm.dev5.routing.service;

import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.entity.EnquiryFlag;
import com.ummm.dev5.routing.enums.FlagStatus;
import com.ummm.dev5.routing.repository.EnquiryFlagRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shared-contact flags (T7). For now only "raise" exists (called by Dev2 through FlagApi);
 * the review screen (GET/PATCH /flags: keep separate or link) will be added here later. ENQ-11.
 */
@Service
public class FlagService {

    private final EnquiryFlagRepository flags;
    private final AuditApi audit;

    public FlagService(EnquiryFlagRepository flags, AuditApi audit) {
        this.flags = flags;
        this.audit = audit;
    }

    /**
     * Raises a flag for two enquiries that share contact details and returns the flag id.
     * If the same pair already has an OPEN flag (in either order) its id is returned and nothing new is saved.
     */
    @Transactional
    public Long raise(String refNo, String otherRefNo, String reason) {
        String a = requireText(refNo, "refNo");
        String b = requireText(otherRefNo, "otherRefNo");
        if (a.equalsIgnoreCase(b)) {
            throw new IllegalArgumentException("An enquiry cannot be flagged against itself");
        }

        Optional<EnquiryFlag> open = flags.findFirstByRefNoAndOtherRefNoAndStatus(a, b, FlagStatus.OPEN)
                .or(() -> flags.findFirstByRefNoAndOtherRefNoAndStatus(b, a, FlagStatus.OPEN));
        if (open.isPresent()) {
            return open.get().getId();
        }

        EnquiryFlag f = new EnquiryFlag();
        f.setRefNo(a);
        f.setOtherRefNo(b);
        f.setReason(reason == null || reason.isBlank() ? null : reason.trim());
        EnquiryFlag saved = flags.save(f);

        audit.log("system", "FLAG_RAISED", "ENQUIRY", a,
                "otherRefNo=" + b + (f.getReason() == null ? "" : ", reason=" + f.getReason()));
        return saved.getId();
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }
}