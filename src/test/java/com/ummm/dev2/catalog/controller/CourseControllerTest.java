package com.ummm.dev2.catalog.controller;

import com.ummm.dev2.catalog.dto.CourseDetailDto;
import com.ummm.dev2.catalog.dto.CourseDocumentDto;
import com.ummm.dev2.catalog.dto.CourseFeeDto;
import com.ummm.dev2.catalog.dto.CourseIntakeDto;
import com.ummm.dev2.catalog.dto.PaymentStructureDto;
import com.ummm.dev2.catalog.service.IitClient;
import com.ummm.shared.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Controller tests for all public /api/v1/courses endpoints.
 * FR-PORT-01, FR-PORT-02, FR-APP-07, FR-PAY-04, FR-CFG-01.
 */
@WebMvcTest(CourseController.class)
@Import(SecurityConfig.class)
class CourseControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private IitClient iitClient;

    @Test
    void PORT01_PORT02_searchCoursesIsPublicAndReturnsLiveMatches() throws Exception {
        CourseDetailDto course = new CourseDetailDto(
                "CS-BSC", "CS-BSC", "BSc (Hons) Computer Science", "Undergraduate",
                "School of Computing", "4 years", List.of("FULL_TIME"), List.of("Colombo"),
                "Core computing", "3 A/L passes");
        when(iitClient.searchCourses("computer")).thenReturn(List.of(course));

        mvc.perform(get("/api/v1/courses").param("q", "computer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("CS-BSC"))
                .andExpect(jsonPath("$[0].name").value("BSc (Hons) Computer Science"));
    }

    @Test
    void PORT02_getCourseReturnsDetailsPublicly() throws Exception {
        CourseDetailDto course = new CourseDetailDto(
                "SE-BENG", "SE-BENG", "BEng (Hons) Software Engineering", "Undergraduate",
                "School of Computing", "4 years", List.of("FULL_TIME"), List.of("Colombo"),
                "Software design", "3 A/L passes");
        when(iitClient.getCourse("SE-BENG")).thenReturn(course);

        mvc.perform(get("/api/v1/courses/SE-BENG"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("SE-BENG"))
                .andExpect(jsonPath("$.faculty").value("School of Computing"));
    }

    @Test
    void APP07_documentsEndpointReturnsMandatoryAndOptionalItems() throws Exception {
        when(iitClient.getDocuments("CS-BSC")).thenReturn(List.of(
                new CourseDocumentDto("OL_RESULTS", "G.C.E. O/L Certificate", true, "Official O/L sheet"),
                new CourseDocumentDto("ENGLISH_CERT", "English Proficiency", false, "Optional")
        ));

        mvc.perform(get("/api/v1/courses/CS-BSC/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("OL_RESULTS"))
                .andExpect(jsonPath("$[0].mandatory").value(true))
                .andExpect(jsonPath("$[1].mandatory").value(false));
    }

    @Test
    void PAY04_feesEndpointReturnsFeeList() throws Exception {
        when(iitClient.getFees("CS-BSC")).thenReturn(List.of(
                new CourseFeeDto("REGISTRATION_FEE", "LKR", new BigDecimal("50000.00"), "Registration")
        ));

        mvc.perform(get("/api/v1/courses/CS-BSC/fees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].feeType").value("REGISTRATION_FEE"))
                .andExpect(jsonPath("$[0].currency").value("LKR"));
    }

    @Test
    void PAY04_paymentStructuresEndpointReturnsOptions() throws Exception {
        when(iitClient.getPaymentStructures("CS-BSC")).thenReturn(List.of(
                new PaymentStructureDto("SEMESTER", "Semester Plan", 2, "2 equal installments")
        ));

        mvc.perform(get("/api/v1/courses/CS-BSC/payment-structures"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("SEMESTER"))
                .andExpect(jsonPath("$[0].installments").value(2));
    }

    @Test
    void PORT02_APP07_intakesEndpointReturnsOpenIntakes() throws Exception {
        when(iitClient.getIntakes("CS-BSC")).thenReturn(List.of(
                new CourseIntakeDto("2027-SEP", "September 2027", 2027, "2027-09-06", "2027-08-20", true)
        ));

        mvc.perform(get("/api/v1/courses/CS-BSC/intakes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("2027-SEP"))
                .andExpect(jsonPath("$[0].open").value(true));
    }

    @Test
    void CFG01_iitOutageReturnsCommon503ApiErrorShape() throws Exception {
        when(iitClient.searchCourses(null)).thenThrow(
                new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "IIT course service is currently unavailable"));

        mvc.perform(get("/api/v1/courses"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.message").value("IIT course service is currently unavailable"));
    }
}
