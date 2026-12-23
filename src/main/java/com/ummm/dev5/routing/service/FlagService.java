package com.ummm.dev5.routing.service;

import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.dto.FlagResponse;
import com.ummm.dev5.routing.entity.EnquiryFlag;
import com.ummm.dev5.routing.enums.FlagStatus;
import com.ummm.dev5.routing.repository.EnquiryFlagRepository;
import com.ummm.shared.response.PageResponse;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Shared-contact flags (T7). ENQ-11.
 * - raise(): called by Dev2 through FlagApi when two enquiries share contact details.
 * - list() and review(): used by FlagController so the Marketing Head can keep the two enquiries
 *   separate or link them.
 */
@Service
public class FlagService {

    // A caller can never ask for more than this many flags per page
    private static final int MAX_PAGE_SIZE = 100;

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

        audit.log(CurrentActor.SYSTEM, AuditAction.FLAG_RAISED, AuditEntity.ENQUIRY, a,
                "otherRefNo=" + b + (f.getReason() == null ? "" : ", reason=" + f.getReason()));
        return saved.getId();
    }

    /**
     * NEW (T7): one page of flags, newest first. Used by GET /flags.
     * @param status only flags in this state (null = all flags)
     */
    @Transactional(readOnly = true)
    public PageResponse<FlagResponse> list(FlagStatus status, int page, int size) {
        // Keep paging values in a safe range
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt", "id"));

        Page<EnquiryFlag> result = (status == null) ? flags.findAll(pageable) : flags.findByStatus(status, pageable);
        return new PageResponse<>(result.getContent().stream().map(FlagResponse::from).toList(),
                safePage, safeSize, result.getTotalElements());
    }

    /**
     * NEW (T7): the Marketing Head decides what happens to an OPEN flag. Used by PATCH /flags/{id}.
     * Rules:
     *   - decision must be KEPT_SEPARATE or LINKED (400 otherwise);
     *   - the flag must exist (404) and still be OPEN (409: a decision cannot be changed afterwards).
     * Saves who decided and when, and writes an audit row (the optional note goes into the audit details).
     */
    @Transactional
    public FlagResponse review(Long id, FlagStatus decision, String note) {
        if (decision == null || decision == FlagStatus.OPEN) {
            throw new IllegalArgumentException("decision must be KEPT_SEPARATE or LINKED");
        }
        EnquiryFlag f = flags.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Flag not found: " + id));
        if (f.getStatus() != FlagStatus.OPEN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Flag " + id + " was already reviewed: " + f.getStatus());
        }

        String actor = CurrentActor.name();           // logged-in staff username
        f.setStatus(decision);
        f.setReviewedBy(actor);
        f.setReviewedAt(Instant.now());
        flags.save(f);

        String cleanNote = (note == null || note.isBlank()) ? null : note.trim();
        audit.log(actor, AuditAction.FLAG_REVIEWED, AuditEntity.ENQUIRY, f.getRefNo(),
                "flagId=" + id + ", otherRefNo=" + f.getOtherRefNo() + ", decision=" + decision
                        + (cleanNote == null ? "" : ", note=" + cleanNote));
        return FlagResponse.from(f);
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }
}