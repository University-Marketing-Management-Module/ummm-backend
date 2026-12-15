package com.ummm.dev2.catalog.service;

import com.ummm.dev2.catalog.api.CourseApi.CourseDto;
import com.ummm.dev2.catalog.dto.CourseDetailDto;
import com.ummm.dev2.catalog.dto.CourseDocumentDto;
import com.ummm.dev2.catalog.dto.CourseFeeDto;
import com.ummm.dev2.catalog.dto.CourseIntakeDto;
import com.ummm.dev2.catalog.dto.PaymentStructureDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/** Unit tests for {@link CourseApiImpl}. FR-CFG-01, FR-APP-07, FR-PAY-04. */
@ExtendWith(MockitoExtension.class)
class CourseApiImplTest {

    @Mock
    private IitClient iitClient;

    @InjectMocks
    private CourseApiImpl courseApi;

    @Test
    void CFG01_getCourseMapsLiveDetailToCourseDto() {
        when(iitClient.getCourse("CS-BSC")).thenReturn(new CourseDetailDto(
                "CS-BSC", "CS-BSC", "BSc (Hons) Computer Science", "Undergraduate",
                "School of Computing", "4 years", List.of("FULL_TIME"), List.of("Colombo"),
                "Summary", "3 A/L passes"));

        CourseDto dto = courseApi.getCourse("CS-BSC");

        assertEquals("CS-BSC", dto.id());
        assertEquals("BSc (Hons) Computer Science", dto.name());
    }

    @Test
    void APP07_documentsAndIntakesMapToContractShapes() {
        when(iitClient.getDocuments("CS-BSC")).thenReturn(List.of(
                new CourseDocumentDto("OL_RESULTS", "O/L Certificate", true, "Mandatory")));
        when(iitClient.getIntakes("CS-BSC")).thenReturn(List.of(
                new CourseIntakeDto("2027-SEP", "September 2027", 2027, "2027-09-06", "2027-08-20", true)));

        List<Map<String, Object>> docs = courseApi.documents("CS-BSC");
        assertEquals(1, docs.size());
        assertEquals("OL_RESULTS", docs.get(0).get("code"));
        assertEquals(true, docs.get(0).get("mandatory"));

        List<Map<String, Object>> intakes = courseApi.intakes("CS-BSC");
        assertEquals(1, intakes.size());
        assertEquals("2027-SEP", intakes.get(0).get("id"));
        assertEquals(2027, intakes.get(0).get("year"));
    }

    @Test
    void PAY04_feesAndPaymentStructuresMapToContractShapes() {
        when(iitClient.getFees("CS-BSC")).thenReturn(List.of(
                new CourseFeeDto("REGISTRATION_FEE", "LKR", new BigDecimal("50000.00"), "One-time")));
        when(iitClient.getPaymentStructures("CS-BSC")).thenReturn(List.of(
                new PaymentStructureDto("SEMESTER", "Semester Plan", 2, "2 installments")));

        List<Map<String, Object>> fees = courseApi.fees("CS-BSC");
        assertEquals(1, fees.size());
        assertEquals("REGISTRATION_FEE", fees.get(0).get("feeType"));
        assertEquals(new BigDecimal("50000.00"), fees.get(0).get("amount"));

        List<Map<String, Object>> structures = courseApi.paymentStructures("CS-BSC");
        assertEquals(1, structures.size());
        assertEquals("SEMESTER", structures.get(0).get("id"));
        assertEquals(2, structures.get(0).get("installments"));
    }
}
