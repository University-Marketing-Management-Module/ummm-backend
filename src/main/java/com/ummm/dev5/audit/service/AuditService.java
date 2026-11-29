package com.ummm.dev5.audit.service;

import com.ummm.dev5.audit.dto.AuditLogDto;
import com.ummm.dev5.audit.entity.AuditLog;
import com.ummm.dev5.audit.repository.AuditLogRepository;
import com.ummm.shared.response.PageResponse;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writes and searches the audit log.
 * Callers: AuditApiImpl (write, used by every module) and AuditController (search).
 * SRS 1.3 / FR-ENQ-10.
 */
@Service
public class AuditService {

    // A caller can never ask for more than 100 rows per page
    private static final int MAX_PAGE_SIZE = 100;

    private final AuditLogRepository repo;

    // Spring injects the repository automatically
    public AuditService(AuditLogRepository repo) {
        this.repo = repo;
    }

    /** Saves one audit row. Called through AuditApi whenever any module changes something. */
    @Transactional
    public void log(String actor, String action, String entityType, String refNo, String details) {
        AuditLog a = new AuditLog();
        a.setActor(actor);
        a.setAction(action);
        a.setEntityType(entityType);
        a.setRefNo(refNo);
        a.setDetails(details);
        repo.save(a); // createdAt is filled automatically
    }

    /** Search for the audit viewer screen. Every filter is optional; newest rows come first. */
    @Transactional(readOnly = true)
    public PageResponse<AuditLogDto> search(String actor, String action, String refNo,
                                            Instant from, Instant to, int page, int size) {
        // Keep paging values in a safe range
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        // Build the WHERE clause: only add a condition when the filter was given
        Specification<AuditLog> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (hasText(actor)) {
                // partial, case-insensitive match
                p.add(cb.like(cb.lower(root.get("actor")), "%" + actor.trim().toLowerCase() + "%"));
            }
            if (hasText(action)) {
                // partial, case-insensitive match
                p.add(cb.like(cb.lower(root.get("action")), "%" + action.trim().toLowerCase() + "%"));
            }
            if (hasText(refNo)) {
                // exact match on the reference number
                p.add(cb.equal(root.get("refNo"), refNo.trim()));
            }
            if (from != null) {
                p.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from)); // on or after
            }
            if (to != null) {
                p.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));      // on or before
            }
            return cb.and(p.toArray(new Predicate[0]));
        };

        // Run the search, newest first
        Page<AuditLog> result = repo.findAll(spec,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt", "id")));

        // Convert entities to DTOs and wrap in the team's standard list response
        return new PageResponse<>(
                result.getContent().stream().map(AuditLogDto::from).toList(),
                safePage, safeSize, result.getTotalElements());
    }

    // true when the text is not null and not empty
    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}