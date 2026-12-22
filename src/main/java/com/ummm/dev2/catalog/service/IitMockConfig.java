package com.ummm.dev2.catalog.service;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlMatching;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;

/**
 * Local WireMock server simulating the external IIT course API on port 9090 by default.
 * Purpose: unblocks local development and Sprint 1 integration without waiting on the external IIT endpoint.
 * Shares a reference-counted WireMock instance per port so multiple Spring test contexts in one JVM do not collide.
 * Disable by setting {@code ummm.iit.mock-enabled=false} when connecting to the real IIT API.
 * Callers: Spring Boot lifecycle; stub definitions also reused by catalog tests. FR-CFG-01, FR-PORT-01, FR-PORT-02, FR-APP-07, FR-PAY-04.
 */
@Configuration
@ConditionalOnProperty(prefix = "ummm.iit", name = "mock-enabled", havingValue = "true", matchIfMissing = true)
public class IitMockConfig {

    private static final Logger log = LoggerFactory.getLogger(IitMockConfig.class);
    private static final Object LOCK = new Object();
    private static final Map<Integer, SharedServer> SHARED_SERVERS = new HashMap<>();

    private static final class SharedServer {
        final WireMockServer server;
        int refCount;

        SharedServer(WireMockServer server) {
            this.server = server;
            this.refCount = 1;
        }
    }

    private final int port;
    private final String apiKey;
    private WireMockServer wireMockServer;
    private int boundPort = -1;

    /**
     * Configures the WireMock server port and expected IIT API key.
     * Callers: Spring configuration injection. FR-CFG-01.
     */
    public IitMockConfig(
            @Value("${ummm.iit.mock-port:9090}") int port,
            @Value("${ummm.iit.api-key:dev}") String apiKey) {
        this.port = port;
        this.apiKey = apiKey;
    }

    /**
     * Starts the WireMock server (or attaches to an already-running instance on the same port) and registers IIT stubs.
     * Callers: Spring lifecycle after bean construction. FR-CFG-01.
     */
    @PostConstruct
    public void start() {
        synchronized (LOCK) {
            if (boundPort >= 0) {
                return;
            }
            if (port > 0) {
                SharedServer existing = SHARED_SERVERS.get(port);
                if (existing != null && existing.server.isRunning()) {
                    existing.refCount++;
                    wireMockServer = existing.server;
                    boundPort = port;
                    log.info("Reusing running WireMock IIT stub server on port {} (refs={})", port, existing.refCount);
                    return;
                }
            }
            WireMockServer server = new WireMockServer(WireMockConfiguration.options().port(port));
            server.start();
            registerStubs(server, apiKey);
            int actualPort = server.port();
            SHARED_SERVERS.put(actualPort, new SharedServer(server));
            wireMockServer = server;
            boundPort = actualPort;
            log.info("Started WireMock IIT stub server on port {}", actualPort);
        }
    }

    /**
     * Releases this instance's reference to the WireMock server, stopping it when the last context shuts down.
     * Callers: Spring lifecycle before context close. FR-CFG-01.
     */
    @PreDestroy
    public void stop() {
        synchronized (LOCK) {
            if (boundPort < 0) {
                return;
            }
            SharedServer shared = SHARED_SERVERS.get(boundPort);
            if (shared != null) {
                shared.refCount--;
                if (shared.refCount <= 0) {
                    SHARED_SERVERS.remove(boundPort);
                    if (shared.server.isRunning()) {
                        shared.server.stop();
                        log.info("Stopped WireMock IIT stub server on port {}", boundPort);
                    }
                }
            }
            wireMockServer = null;
            boundPort = -1;
        }
    }

    int getBoundPort() {
        return boundPort;
    }

    boolean isRunning() {
        return wireMockServer != null && wireMockServer.isRunning();
    }

    /**
     * Registers sample IIT course, document, fee, payment-structure, and intake stubs on the given WireMock server.
     * Callers: {@link #start()} and catalog WireMock integration tests. FR-CFG-01.
     */
    public static void registerStubs(WireMockServer server, String expectedApiKey) {
        String coursesJson = "[" + CS_BSC_JSON + "," + SE_BENG_JSON + "," + DS_BSC_JSON + "," + AI_MSC_JSON + "]";

        server.stubFor(get(urlPathEqualTo("/courses"))
                .withHeader("X-API-Key", equalTo(expectedApiKey))
                .willReturn(jsonOk(coursesJson)));

        stubCourse(server, expectedApiKey, "CS-BSC", CS_BSC_JSON, DOCUMENTS_UNDERGRAD_JSON, FEES_UNDERGRAD_JSON);
        stubCourse(server, expectedApiKey, "SE-BENG", SE_BENG_JSON, DOCUMENTS_UNDERGRAD_JSON, FEES_ENG_JSON);
        stubCourse(server, expectedApiKey, "DS-BSC", DS_BSC_JSON, DOCUMENTS_UNDERGRAD_JSON, FEES_UNDERGRAD_JSON);
        stubCourse(server, expectedApiKey, "AI-MSC", AI_MSC_JSON, DOCUMENTS_POSTGRAD_JSON, FEES_POSTGRAD_JSON);

        server.stubFor(get(urlMatching("/courses/[^/]+(/.*)?"))
                .atPriority(10)
                .withHeader("X-API-Key", equalTo(expectedApiKey))
                .willReturn(aResponse()
                        .withStatus(404)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"Course not found\"}")));
    }

    private static void stubCourse(WireMockServer server, String expectedApiKey, String id,
                                   String courseJson, String documentsJson, String feesJson) {
        server.stubFor(get(urlPathEqualTo("/courses/" + id))
                .atPriority(1)
                .withHeader("X-API-Key", equalTo(expectedApiKey))
                .willReturn(jsonOk(courseJson)));

        server.stubFor(get(urlPathEqualTo("/courses/" + id + "/documents"))
                .atPriority(1)
                .withHeader("X-API-Key", equalTo(expectedApiKey))
                .willReturn(jsonOk(documentsJson)));

        server.stubFor(get(urlPathEqualTo("/courses/" + id + "/fees"))
                .atPriority(1)
                .withHeader("X-API-Key", equalTo(expectedApiKey))
                .willReturn(jsonOk(feesJson)));

        server.stubFor(get(urlPathEqualTo("/courses/" + id + "/payment-structures"))
                .atPriority(1)
                .withHeader("X-API-Key", equalTo(expectedApiKey))
                .willReturn(jsonOk(PAYMENT_STRUCTURES_JSON)));

        server.stubFor(get(urlPathEqualTo("/courses/" + id + "/intakes"))
                .atPriority(1)
                .withHeader("X-API-Key", equalTo(expectedApiKey))
                .willReturn(jsonOk(INTAKES_JSON)));
    }

    private static com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder jsonOk(String body) {
        return aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody(body);
    }

    private static final String CS_BSC_JSON = """
            {
              "id": "CS-BSC",
              "code": "CS-BSC",
              "name": "BSc (Hons) Computer Science",
              "level": "Undergraduate",
              "faculty": "School of Computing",
              "duration": "4 years",
              "studyModes": ["FULL_TIME", "PART_TIME"],
              "branches": ["Colombo", "Kandy"],
              "summary": "Core software development, algorithms, systems architecture, and AI foundations.",
              "entryRequirements": "3 A/L passes or recognized Foundation Certificate"
            }""";

    private static final String SE_BENG_JSON = """
            {
              "id": "SE-BENG",
              "code": "SE-BENG",
              "name": "BEng (Hons) Software Engineering",
              "level": "Undergraduate",
              "faculty": "School of Computing",
              "duration": "4 years",
              "studyModes": ["FULL_TIME"],
              "branches": ["Colombo"],
              "summary": "Industry-focused software design, testing, cloud engineering, and DevOps.",
              "entryRequirements": "3 A/L passes including Mathematics or IT"
            }""";

    private static final String DS_BSC_JSON = """
            {
              "id": "DS-BSC",
              "code": "DS-BSC",
              "name": "BSc (Hons) Data Science",
              "level": "Undergraduate",
              "faculty": "School of Computing",
              "duration": "4 years",
              "studyModes": ["FULL_TIME"],
              "branches": ["Colombo", "Galle"],
              "summary": "Applied statistics, machine learning, data pipelines, and visual analytics.",
              "entryRequirements": "3 A/L passes with Mathematics"
            }""";

    private static final String AI_MSC_JSON = """
            {
              "id": "AI-MSC",
              "code": "AI-MSC",
              "name": "MSc Artificial Intelligence",
              "level": "Postgraduate",
              "faculty": "School of Computing",
              "duration": "2 years",
              "studyModes": ["PART_TIME", "WEEKEND"],
              "branches": ["Colombo"],
              "summary": "Deep learning, natural language processing, and intelligent systems research.",
              "entryRequirements": "Bachelor's degree in Computing, Engineering, or equivalent"
            }""";

    private static final String DOCUMENTS_UNDERGRAD_JSON = """
            [
              {"code": "ID_PROOF", "name": "National Identity Card or Passport", "mandatory": true, "description": "Valid government-issued identification"},
              {"code": "OL_RESULTS", "name": "G.C.E. O/L Certificate", "mandatory": true, "description": "Official Ordinary Level result sheet"},
              {"code": "AL_RESULTS", "name": "G.C.E. A/L Certificate", "mandatory": true, "description": "Official Advanced Level result sheet or pending slip"},
              {"code": "ENGLISH_CERT", "name": "English Proficiency Certificate", "mandatory": false, "description": "IELTS or equivalent if available"},
              {"code": "RECOMMENDATION", "name": "School/Employer Recommendation Letter", "mandatory": false, "description": "Optional supporting reference"}
            ]""";

    private static final String DOCUMENTS_POSTGRAD_JSON = """
            [
              {"code": "ID_PROOF", "name": "National Identity Card or Passport", "mandatory": true, "description": "Valid government-issued identification"},
              {"code": "DEGREE_CERT", "name": "Bachelor's Degree Certificate & Transcript", "mandatory": true, "description": "Official degree certificate and full academic transcript"},
              {"code": "CV", "name": "Curriculum Vitae", "mandatory": true, "description": "Updated academic and work history"},
              {"code": "RECOMMENDATION", "name": "Academic/Professional Reference", "mandatory": false, "description": "Optional referee letter"}
            ]""";

    private static final String FEES_UNDERGRAD_JSON = """
            [
              {"feeType": "REGISTRATION_FEE", "currency": "LKR", "amount": 50000.00, "description": "One-time registration fee"},
              {"feeType": "TUITION_SEMESTER", "currency": "LKR", "amount": 295000.00, "description": "Per-semester tuition fee"},
              {"feeType": "EXAM_FEE", "currency": "LKR", "amount": 15000.00, "description": "Per-semester examination fee"}
            ]""";

    private static final String FEES_ENG_JSON = """
            [
              {"feeType": "REGISTRATION_FEE", "currency": "LKR", "amount": 50000.00, "description": "One-time registration fee"},
              {"feeType": "TUITION_SEMESTER", "currency": "LKR", "amount": 325000.00, "description": "Per-semester engineering tuition fee"},
              {"feeType": "LAB_FEE", "currency": "LKR", "amount": 20000.00, "description": "Per-semester laboratory access fee"}
            ]""";

    private static final String FEES_POSTGRAD_JSON = """
            [
              {"feeType": "REGISTRATION_FEE", "currency": "LKR", "amount": 60000.00, "description": "One-time postgraduate registration fee"},
              {"feeType": "TUITION_TOTAL", "currency": "LKR", "amount": 950000.00, "description": "Full programme tuition fee"}
            ]""";

    private static final String PAYMENT_STRUCTURES_JSON = """
            [
              {"id": "FULL", "name": "Full Annual Payment", "installments": 1, "scheduleSummary": "100% payable prior to semester commencement"},
              {"id": "SEMESTER", "name": "Semester Plan", "installments": 2, "scheduleSummary": "2 equal installments per academic year"},
              {"id": "MONTHLY", "name": "Monthly Installment Plan", "installments": 10, "scheduleSummary": "10 monthly installments across the academic year"}
            ]""";

    private static final String INTAKES_JSON = """
            [
              {"id": "2027-JAN", "label": "January 2027", "year": 2027, "startDate": "2027-01-18", "applicationDeadline": "2027-01-05", "open": true},
              {"id": "2027-MAY", "label": "May 2027", "year": 2027, "startDate": "2027-05-10", "applicationDeadline": "2027-04-25", "open": true},
              {"id": "2027-SEP", "label": "September 2027", "year": 2027, "startDate": "2027-09-06", "applicationDeadline": "2027-08-20", "open": true}
            ]""";
}
