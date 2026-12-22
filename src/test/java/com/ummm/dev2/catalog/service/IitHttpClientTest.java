package com.ummm.dev2.catalog.service;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import com.ummm.dev2.catalog.dto.CourseDetailDto;
import com.ummm.shared.events.Events;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * WireMock integration tests for {@link IitHttpClient}: URL, auth header, timeout, retry, and {@link Events.IitApiFailed}.
 * FR-CFG-01, FR-PORT-01, FR-PORT-02, FR-APP-07, FR-PAY-04, FR-ENQ-08.
 */
class IitHttpClientTest {

    private WireMockServer wireMock;
    private ApplicationEventPublisher events;
    private IitHttpClient client;

    @BeforeEach
    void setUp() {
        wireMock = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        wireMock.start();
        IitMockConfig.registerStubs(wireMock, "test-secret");

        events = mock(ApplicationEventPublisher.class);
        client = new IitHttpClient(
                wireMock.baseUrl(),
                "test-secret",
                500L,
                500L,
                3,
                10L,
                events
        );
    }

    @AfterEach
    void tearDown() {
        if (wireMock != null) {
            wireMock.stop();
        }
    }

    @Test
    void CFG01_searchAndFetchCourseEndpointsReturnStubbedDataWithApiKey() {
        List<CourseDetailDto> all = client.searchCourses(null);
        assertEquals(4, all.size());

        List<CourseDetailDto> filtered = client.searchCourses("software");
        assertEquals(1, filtered.size());
        assertEquals("SE-BENG", filtered.get(0).id());

        assertEquals("BSc (Hons) Computer Science", client.getCourse("CS-BSC").name());
        assertFalse(client.getDocuments("CS-BSC").isEmpty());
        assertFalse(client.getFees("CS-BSC").isEmpty());
        assertFalse(client.getPaymentStructures("CS-BSC").isEmpty());
        assertFalse(client.getIntakes("CS-BSC").isEmpty());

        verify(events, never()).publishEvent(any());
    }

    @Test
    void CFG01_transientServerErrorRetriesAndSucceeds() {
        wireMock.stubFor(get(urlPathEqualTo("/courses/RETRY-OK"))
                .atPriority(1)
                .inScenario("TransientFailure")
                .whenScenarioStateIs(Scenario.STARTED)
                .willReturn(aResponse().withStatus(503))
                .willSetStateTo("SECOND_FAILURE"));

        wireMock.stubFor(get(urlPathEqualTo("/courses/RETRY-OK"))
                .atPriority(1)
                .inScenario("TransientFailure")
                .whenScenarioStateIs("SECOND_FAILURE")
                .willReturn(aResponse().withStatus(503))
                .willSetStateTo("RECOVERED"));

        wireMock.stubFor(get(urlPathEqualTo("/courses/RETRY-OK"))
                .atPriority(1)
                .inScenario("TransientFailure")
                .whenScenarioStateIs("RECOVERED")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"id\":\"RETRY-OK\",\"code\":\"RETRY-OK\",\"name\":\"Recovered Course\"}")));

        CourseDetailDto result = client.getCourse("RETRY-OK");

        assertEquals("RETRY-OK", result.id());
        wireMock.verify(3, getRequestedFor(urlPathEqualTo("/courses/RETRY-OK")));
        verify(events, never()).publishEvent(any());
    }

    @Test
    void CFG01_ENQ08_exhaustedRetriesPublishIitApiFailedAndThrow503() {
        wireMock.stubFor(get(urlPathEqualTo("/courses/DOWN"))
                .atPriority(1)
                .willReturn(aResponse().withStatus(503).withBody("upstream error")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> client.getCourse("DOWN"));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatusCode());
        wireMock.verify(3, getRequestedFor(urlPathEqualTo("/courses/DOWN")));

        ArgumentCaptor<Events.IitApiFailed> eventCaptor = ArgumentCaptor.forClass(Events.IitApiFailed.class);
        verify(events, times(1)).publishEvent(eventCaptor.capture());
        assertEquals("/courses/DOWN", eventCaptor.getValue().endpoint());
        assertNotNull(eventCaptor.getValue().reason());
    }

    @Test
    void CFG01_ENQ08_readTimeoutRetriesAndPublishesIitApiFailed() {
        wireMock.stubFor(get(urlPathEqualTo("/courses/SLOW"))
                .atPriority(1)
                .willReturn(aResponse()
                        .withStatus(200)
                        .withFixedDelay(900)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{}")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> client.getCourse("SLOW"));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatusCode());
        wireMock.verify(3, getRequestedFor(urlPathEqualTo("/courses/SLOW")));
        verify(events, times(1)).publishEvent(any(Events.IitApiFailed.class));
    }

    @Test
    void PORT02_unknownCourseReturns404WithoutRetryingOrPublishingFailure() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> client.getCourse("UNKNOWN-99"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        wireMock.verify(1, getRequestedFor(urlPathEqualTo("/courses/UNKNOWN-99")));
        verify(events, never()).publishEvent(any());
    }
}
