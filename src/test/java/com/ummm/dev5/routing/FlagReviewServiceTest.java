package com.ummm.dev5.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.dto.FlagResponse;
import com.ummm.dev5.routing.entity.EnquiryFlag;
import com.ummm.dev5.routing.enums.FlagStatus;
import com.ummm.dev5.routing.repository.EnquiryFlagRepository;
import com.ummm.dev5.routing.service.AuditAction;
import com.ummm.dev5.routing.service.AuditEntity;
import com.ummm.dev5.routing.service.FlagService;
import com.ummm.shared.response.PageResponse;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;

/** Unit tests for listing and reviewing shared-contact flags. ENQ-11. */
class FlagReviewServiceTest {

    private final EnquiryFlagRepository flags = mock(EnquiryFlagRepository.class);
    private final AuditApi audit = mock(AuditApi.class);
    private final FlagService service = new FlagService(flags, audit);

    /** A new flag is OPEN by default. */
    private EnquiryFlag openFlag() {
        EnquiryFlag f = new EnquiryFlag();
        f.setRefNo("ENQ-1");
        f.setOtherRefNo("ENQ-2");
        f.setReason("same phone");
        return f;
    }

    @Test
    void ENQ11_review_link_saves_decision_reviewer_and_audit() {
        EnquiryFlag flag = openFlag();
        when(flags.findById(5L)).thenReturn(Optional.of(flag));

        FlagResponse r = service.review(5L, FlagStatus.LINKED, "  Same family ");

        assertEquals(FlagStatus.LINKED, r.status());
        assertNotNull(r.reviewedBy());
        assertNotNull(r.reviewedAt());
        verify(flags).save(flag);
        verify(audit).log(anyString(), eq(AuditAction.FLAG_REVIEWED), eq(AuditEntity.ENQUIRY), eq("ENQ-1"),
                eq("flagId=5, otherRefNo=ENQ-2, decision=LINKED, note=Same family"));
    }

    @Test
    void ENQ11_review_keep_separate_works_without_a_note() {
        EnquiryFlag flag = openFlag();
        when(flags.findById(6L)).thenReturn(Optional.of(flag));

        FlagResponse r = service.review(6L, FlagStatus.KEPT_SEPARATE, null);

        assertEquals(FlagStatus.KEPT_SEPARATE, r.status());
        verify(audit).log(anyString(), eq(AuditAction.FLAG_REVIEWED), eq(AuditEntity.ENQUIRY), eq("ENQ-1"),
                eq("flagId=6, otherRefNo=ENQ-2, decision=KEPT_SEPARATE"));
    }

    @Test
    void ENQ11_decision_must_not_be_open_or_missing() {
        assertThrows(IllegalArgumentException.class, () -> service.review(5L, FlagStatus.OPEN, null));
        assertThrows(IllegalArgumentException.class, () -> service.review(5L, null, null));
        verify(flags, never()).save(any());
    }

    @Test
    void ENQ11_unknown_flag_is_404() {
        when(flags.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.review(99L, FlagStatus.LINKED, null));
        assertEquals(404, e.getStatusCode().value());
    }

    @Test
    void ENQ11_flag_already_reviewed_is_409_and_unchanged() {
        EnquiryFlag flag = openFlag();
        flag.setStatus(FlagStatus.LINKED);
        when(flags.findById(5L)).thenReturn(Optional.of(flag));

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.review(5L, FlagStatus.KEPT_SEPARATE, null));
        assertEquals(409, e.getStatusCode().value());
        assertEquals(FlagStatus.LINKED, flag.getStatus());
        verify(flags, never()).save(any());
    }

    @Test
    void ENQ11_list_filters_by_status() {
        when(flags.findByStatus(eq(FlagStatus.OPEN), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(openFlag()), PageRequest.of(0, 20), 1));

        PageResponse<FlagResponse> page = service.list(FlagStatus.OPEN, 0, 20);

        assertEquals(1, page.content().size());
        assertEquals(1L, page.totalElements());
        assertEquals("ENQ-2", page.content().get(0).otherRefNo());
    }

    @Test
    void ENQ11_list_without_status_returns_all_and_caps_page_size() {
        when(flags.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(openFlag())));

        PageResponse<FlagResponse> page = service.list(null, -5, 1000);

        ArgumentCaptor<Pageable> c = ArgumentCaptor.forClass(Pageable.class);
        verify(flags).findAll(c.capture());
        assertEquals(0, c.getValue().getPageNumber());     // negative page becomes 0
        assertEquals(100, c.getValue().getPageSize());     // size is capped at the maximum
        assertEquals(1, page.content().size());
    }
}