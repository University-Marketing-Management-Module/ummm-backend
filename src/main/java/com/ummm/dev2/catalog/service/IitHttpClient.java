package com.ummm.dev2.catalog.service;

import com.ummm.dev2.catalog.dto.CourseDetailDto;
import com.ummm.dev2.catalog.dto.CourseDocumentDto;
import com.ummm.dev2.catalog.dto.CourseFeeDto;
import com.ummm.dev2.catalog.dto.CourseIntakeDto;
import com.ummm.dev2.catalog.dto.PaymentStructureDto;
import com.ummm.shared.events.Events;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * HTTP implementation of {@link IitClient} configured via application properties (URL, API key, timeout, retry).
 * Purpose: fetches live course data from IIT (or WireMock) without storing any permanent copy; publishes {@link Events.IitApiFailed} on outage.
 * Callers: CourseController, CourseApiImpl (via {@link IitClient}). FR-CFG-01, FR-ENQ-08.
 */
@Service
public class IitHttpClient implements IitClient {

    private static final Logger log = LoggerFactory.getLogger(IitHttpClient.class);

    private static final ParameterizedTypeReference<List<CourseDetailDto>> COURSE_LIST_TYPE =
            new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<CourseDocumentDto>> DOCUMENT_LIST_TYPE =
            new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<CourseFeeDto>> FEE_LIST_TYPE =
            new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<PaymentStructureDto>> PAYMENT_STRUCTURE_LIST_TYPE =
            new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<CourseIntakeDto>> INTAKE_LIST_TYPE =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;
    private final ApplicationEventPublisher events;
    private final int maxAttempts;
    private final long retryDelayMs;

    /**
     * Builds the IIT HTTP client from externalized configuration.
     * Callers: Spring dependency injection and unit/WireMock tests. FR-CFG-01.
     */
    @Autowired
    public IitHttpClient(
            @Value("${ummm.iit.base-url:http://localhost:9090}") String baseUrl,
            @Value("${ummm.iit.api-key:dev}") String apiKey,
            @Value("${ummm.iit.connect-timeout-ms:2000}") long connectTimeoutMs,
            @Value("${ummm.iit.read-timeout-ms:3000}") long readTimeoutMs,
            @Value("${ummm.iit.max-attempts:3}") int maxAttempts,
            @Value("${ummm.iit.retry-delay-ms:150}") long retryDelayMs,
            ApplicationEventPublisher events) {
        this.events = events;
        this.maxAttempts = Math.max(1, maxAttempts);
        this.retryDelayMs = Math.max(0L, retryDelayMs);

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(Math.max(100L, connectTimeoutMs)));
        requestFactory.setReadTimeout(Duration.ofMillis(Math.max(100L, readTimeoutMs)));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .defaultHeader("X-API-Key", apiKey)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    /**
     * Searches live IIT programmes, forwarding optional keyword {@code q} and filtering client-side if needed.
     * Callers: CourseController. FR-PORT-01, FR-PORT-02, FR-CFG-01.
     */
    @Override
    public List<CourseDetailDto> searchCourses(String query) {
        String trimmed = query == null ? "" : query.trim();
        String endpoint = trimmed.isEmpty() ? "/courses" : "/courses?q=" + trimmed;

        List<CourseDetailDto> courses = executeWithRetry(endpoint, () ->
                restClient.get()
                        .uri(uriBuilder -> {
                            uriBuilder.path("/courses");
                            if (!trimmed.isEmpty()) {
                                uriBuilder.queryParam("q", trimmed);
                            }
                            return uriBuilder.build();
                        })
                        .retrieve()
                        .body(COURSE_LIST_TYPE));

        List<CourseDetailDto> safeCourses = courses == null ? List.of() : courses;
        if (trimmed.isEmpty()) {
            return safeCourses;
        }
        String needle = trimmed.toLowerCase(Locale.ROOT);
        return safeCourses.stream()
                .filter(c -> matchesQuery(c, needle))
                .toList();
    }

    /**
     * Fetches one live programme by ID.
     * Callers: CourseController, CourseApiImpl. FR-PORT-02, FR-CFG-01.
     */
    @Override
    public CourseDetailDto getCourse(String id) {
        String courseId = requireCourseId(id);
        return executeWithRetry("/courses/" + courseId, () ->
                restClient.get()
                        .uri("/courses/{id}", courseId)
                        .retrieve()
                        .body(CourseDetailDto.class));
    }

    /**
     * Fetches mandatory and optional documents for a programme.
     * Callers: CourseController, CourseApiImpl. FR-APP-07, FR-CFG-01.
     */
    @Override
    public List<CourseDocumentDto> getDocuments(String id) {
        String courseId = requireCourseId(id);
        List<CourseDocumentDto> docs = executeWithRetry("/courses/" + courseId + "/documents", () ->
                restClient.get()
                        .uri("/courses/{id}/documents", courseId)
                        .retrieve()
                        .body(DOCUMENT_LIST_TYPE));
        return docs == null ? List.of() : docs;
    }

    /**
     * Fetches fee items for a programme.
     * Callers: CourseController, CourseApiImpl. FR-PAY-04, FR-CFG-01.
     */
    @Override
    public List<CourseFeeDto> getFees(String id) {
        String courseId = requireCourseId(id);
        List<CourseFeeDto> fees = executeWithRetry("/courses/" + courseId + "/fees", () ->
                restClient.get()
                        .uri("/courses/{id}/fees", courseId)
                        .retrieve()
                        .body(FEE_LIST_TYPE));
        return fees == null ? List.of() : fees;
    }

    /**
     * Fetches payment structure options for a programme.
     * Callers: CourseController, CourseApiImpl. FR-PAY-04, FR-CFG-01.
     */
    @Override
    public List<PaymentStructureDto> getPaymentStructures(String id) {
        String courseId = requireCourseId(id);
        List<PaymentStructureDto> structures = executeWithRetry("/courses/" + courseId + "/payment-structures", () ->
                restClient.get()
                        .uri("/courses/{id}/payment-structures", courseId)
                        .retrieve()
                        .body(PAYMENT_STRUCTURE_LIST_TYPE));
        return structures == null ? List.of() : structures;
    }

    /**
     * Fetches intake options for a programme.
     * Callers: CourseController, CourseApiImpl. FR-PORT-02, FR-APP-07, FR-CFG-01.
     */
    @Override
    public List<CourseIntakeDto> getIntakes(String id) {
        String courseId = requireCourseId(id);
        List<CourseIntakeDto> intakes = executeWithRetry("/courses/" + courseId + "/intakes", () ->
                restClient.get()
                        .uri("/courses/{id}/intakes", courseId)
                        .retrieve()
                        .body(INTAKE_LIST_TYPE));
        return intakes == null ? List.of() : intakes;
    }

    private <T> T executeWithRetry(String endpoint, Supplier<T> action) {
        RestClientException lastError = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return action.get();
            } catch (HttpClientErrorException.NotFound ex) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found at IIT: " + endpoint, ex);
            } catch (HttpClientErrorException ex) {
                // Auth/client errors (400/401/403) will not succeed on retry, but still mean IIT integration failed.
                lastError = ex;
                break;
            } catch (RestClientException ex) {
                lastError = ex;
                log.warn("IIT request to {} failed on attempt {}/{}: {}",
                        endpoint, attempt, maxAttempts, ex.getMessage());
                if (attempt < maxAttempts) {
                    sleepBeforeRetry();
                }
            }
        }

        String reason = lastError != null && lastError.getMessage() != null
                ? lastError.getMessage()
                : "Unknown IIT client error";
        events.publishEvent(new Events.IitApiFailed(endpoint, reason));
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "IIT course service is currently unavailable", lastError);
    }

    private void sleepBeforeRetry() {
        if (retryDelayMs <= 0L) {
            return;
        }
        try {
            Thread.sleep(retryDelayMs);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private static String requireCourseId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Course id is required.");
        }
        return id.trim();
    }

    private static boolean matchesQuery(CourseDetailDto course, String needle) {
        return containsIgnoreCase(course.id(), needle)
                || containsIgnoreCase(course.code(), needle)
                || containsIgnoreCase(course.name(), needle)
                || containsIgnoreCase(course.faculty(), needle)
                || containsIgnoreCase(course.level(), needle);
    }

    private static boolean containsIgnoreCase(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }
}
