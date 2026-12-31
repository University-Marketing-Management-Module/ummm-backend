package com.ummm.dev4.application.service;

import com.ummm.dev4.application.dto.ApplicationListItem;
import com.ummm.dev4.application.entity.Application;
import com.ummm.dev4.application.repository.ApplicationRepository;
import com.ummm.shared.response.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// The list of applications for staff review, with filters (API_CONTRACT: GET /applications).
@Service
public class ApplicationListService {

    static final int MAX_SIZE = 100;

    private final ApplicationRepository applicationRepository;

    public ApplicationListService(ApplicationRepository applicationRepository) {
        this.applicationRepository = applicationRepository;
    }

    // status: DRAFT or SUBMITTED. documentStatus: NOT_STARTED, INCOMPLETE or COMPLETE.
    // refNo: part of the enquiry reference, any case. Empty filters are ignored. Newest first.
    @Transactional(readOnly = true)
    public PageResponse<ApplicationListItem> list(String status, String documentStatus, String refNo,
                                                  int page, int size) {
        Specification<Application> filter = Specification.where(null);
        if (hasText(status)) {
            String wanted = status.trim();
            filter = filter.and((root, query, cb) -> cb.equal(root.get("status"), wanted));
        }
        if (hasText(documentStatus)) {
            String wanted = documentStatus.trim();
            filter = filter.and((root, query, cb) -> cb.equal(root.get("documentStatus"), wanted));
        }
        if (hasText(refNo)) {
            String part = "%" + escapeLike(refNo.trim().toLowerCase()) + "%";
            filter = filter.and((root, query, cb) -> cb.like(cb.lower(root.get("refNo")), part, '\\'));
        }

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_SIZE);
        Page<Application> result = applicationRepository.findAll(filter,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))));

        return new PageResponse<>(
                result.getContent().stream().map(ApplicationListService::toItem).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements());
    }

    private static ApplicationListItem toItem(Application a) {
        return new ApplicationListItem(a.getId(), a.getRefNo(), a.getStatus(), a.getDocumentStatus(),
                a.getProgramme(), a.getCreatedAt(), a.getSubmittedAt());
    }

    // The characters % and _ mean "anything" in a LIKE search, so a typed % or _ is made literal.
    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}