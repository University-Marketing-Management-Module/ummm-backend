package com.ummm.dev4.application.service;

import com.ummm.dev4.application.dto.ApplicationListItem;
import com.ummm.dev4.application.entity.Application;
import com.ummm.dev4.application.repository.ApplicationRepository;
import com.ummm.shared.response.PageResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Tests the staff application list: mapping, paging limits and sort order.
@ExtendWith(MockitoExtension.class)
class ApplicationListServiceTest {

    @Mock private ApplicationRepository applicationRepository;

    @SuppressWarnings("unchecked")
    private Pageable askFor(String status, String documents, String refNo, int page, int size, Page<Application> result) {
        when(applicationRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(result);
        new ApplicationListService(applicationRepository).list(status, documents, refNo, page, size);
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(applicationRepository).findAll(any(Specification.class), pageable.capture());
        return pageable.getValue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void mapsApplicationsToListItemsAndKeepsPagingNumbers() {
        Application application = new Application("ENQ-1");
        when(applicationRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(application),
                        org.springframework.data.domain.PageRequest.of(1, 5), 11));

        PageResponse<ApplicationListItem> response =
                new ApplicationListService(applicationRepository).list(null, null, null, 1, 5);

        assertEquals(1, response.content().size());
        ApplicationListItem item = response.content().get(0);
        assertEquals("ENQ-1", item.refNo());
        assertEquals("DRAFT", item.status());
        assertEquals("NOT_STARTED", item.documentStatus());
        assertEquals(1, response.page());
        assertEquals(5, response.size());
        assertEquals(11, response.totalElements());
    }

    @Test
    void sizeIsLimitedAndNegativePageBecomesZero() {
        Pageable pageable = askFor(null, null, null, -3, 5000, Page.empty());

        assertEquals(0, pageable.getPageNumber());
        assertEquals(ApplicationListService.MAX_SIZE, pageable.getPageSize());
    }

    @Test
    void sizeBelowOneBecomesOne() {
        assertEquals(1, askFor(null, null, null, 0, 0, Page.empty()).getPageSize());
    }

    @Test
    void newestApplicationsComeFirst() {
        Pageable pageable = askFor("SUBMITTED", "COMPLETE", "enq", 0, 20, Page.empty());

        assertEquals("createdAt: DESC,id: DESC", pageable.getSort().toString());
    }
}