package com.ummm.dev5.routing;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.*;

import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev5.routing.service.ManagerEnquiryService;
import com.ummm.shared.response.PageResponse;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ManagerEnquiryServiceTest {

    private final EnquiryApi enquiries = mock(EnquiryApi.class);
    private final ManagerEnquiryService service = new ManagerEnquiryService(enquiries);

    @Test
    void ENQ12_blank_filters_are_ignored_and_size_is_limited() {
        service.list("EVENT", " ", null, null, -1, 500);

        verify(enquiries).search(Map.of("source", "EVENT"), 0, 100);
    }

    @Test
    void ENQ12_csv_escapes_quotes_and_formulas() {
        var row = new EnquiryApi.EnquiryDto("ENQ-1", "NEW", "NEED_COUNSELLOR", "CS", "WEB",
                "Mr", "=SUM(A1)", null, "Perera", "18_OR_OVER", "Say \"hi\", please");
        when(enquiries.search(anyMap(), anyInt(), anyInt()))
                .thenReturn(new PageResponse<>(List.of(row), 0, 100, 1));

        String csv = service.exportCsv(null, null, null, null);

        assertTrue(csv.contains("\"'=SUM(A1)\""));
        assertTrue(csv.contains("\"Say \"\"hi\"\", please\""));
    }
}