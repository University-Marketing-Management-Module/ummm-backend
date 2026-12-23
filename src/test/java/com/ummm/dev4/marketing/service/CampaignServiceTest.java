package com.ummm.dev4.marketing.service;

import com.ummm.dev4.marketing.dto.CampaignRequest;
import com.ummm.dev4.marketing.dto.CampaignResponse;
import com.ummm.dev4.marketing.entity.Campaign;
import com.ummm.dev4.marketing.repository.CampaignRepository;
import com.ummm.dev5.audit.api.AuditApi;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// Tests the campaign rules: code format, unique code, fixed code, dates.
@ExtendWith(MockitoExtension.class)
class CampaignServiceTest {

    @Mock private CampaignRepository campaignRepository;
    @Mock private AuditApi auditApi;

    private CampaignService service() {
        return new CampaignService(campaignRepository, auditApi);
    }

    private static CampaignRequest request(String code, String name, LocalDate start, LocalDate end,
                                           Boolean active) {
        return new CampaignRequest(code, name, "  About  ", start, end, active);
    }

    private static int status(ResponseStatusException e) {
        return e.getStatusCode().value();
    }

    // The code is cleaned, the text is trimmed, a new campaign is active.
    @Test
    void createCleansCodeAndSaves() {
        CampaignResponse response = service().create(request(
                        " open-day-2027 ", "  Open Day ", LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31), null),
                "staff1");

        ArgumentCaptor<Campaign> saved = ArgumentCaptor.forClass(Campaign.class);
        verify(campaignRepository).save(saved.capture());
        assertEquals("OPEN-DAY-2027", saved.getValue().getCode());
        assertEquals("Open Day", saved.getValue().getName());
        assertEquals("About", saved.getValue().getDescription());
        assertTrue(saved.getValue().isActive());
        assertEquals("OPEN-DAY-2027", response.code());
        verify(auditApi).log(eq("staff1"), eq("CAMPAIGN_CREATED"), eq("CAMPAIGN"),
                eq("OPEN-DAY-2027"), anyString());
    }

    @Test
    void createRejectsBadCode() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service().create(request("-bad", "Name", null, null, null), "staff1"));

        assertEquals(400, status(ex));
        verify(campaignRepository, never()).save(any());
    }

    // No code given: it is generated from the name.
    @Test
    void createGeneratesCodeFromNameWhenMissing() {
        CampaignResponse response = service().create(
                request(null, "Open Day 2027", null, null, null), "staff1");

        assertEquals("OPEN-DAY-2027", response.code());
    }

    // The generated code is already used: -2 is added, then -3 and so on.
    @Test
    void generatedCodeGetsASuffixWhenTaken() {
        when(campaignRepository.existsByCode("OPEN-DAY-2027")).thenReturn(true);
        when(campaignRepository.existsByCode("OPEN-DAY-2027-2")).thenReturn(true);

        CampaignResponse response = service().create(
                request("  ", "Open Day 2027", null, null, null), "staff1");

        assertEquals("OPEN-DAY-2027-3", response.code());
    }

    @Test
    void createRejectsDuplicateCode() {
        when(campaignRepository.existsByCode("CMP-1")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service().create(request("cmp-1", "Name", null, null, null), "staff1"));

        assertEquals(409, status(ex));
        verify(campaignRepository, never()).save(any());
    }

    // The database unique rule wins if two people create the same code at once.
    @Test
    void createTurnsDatabaseDuplicateIntoConflict() {
        when(campaignRepository.save(any(Campaign.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service().create(request("CMP-1", "Name", null, null, null), "staff1"));

        assertEquals(409, status(ex));
    }

    @Test
    void createRejectsEndDateBeforeStartDate() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service().create(request("CMP-1", "Name",
                        LocalDate.of(2027, 2, 1), LocalDate.of(2027, 1, 1), null), "staff1"));

        assertEquals(400, status(ex));
    }

    // Name, dates and active can change; the code stays (same code in any case is fine).
    @Test
    void updateChangesFieldsButKeepsCode() {
        Campaign existing = new Campaign("CMP-1", "Old");
        when(campaignRepository.findById(5L)).thenReturn(Optional.of(existing));

        CampaignResponse response = service().update(5L,
                request("cmp-1", "New name", LocalDate.of(2027, 3, 1), null, false), "staff1");

        assertEquals("CMP-1", response.code());
        assertEquals("New name", response.name());
        assertFalse(response.active());
        verify(campaignRepository).save(existing);
        verify(auditApi).log(eq("staff1"), eq("CAMPAIGN_UPDATED"), eq("CAMPAIGN"),
                eq("CMP-1"), anyString());
    }

    // Leaving code and active out keeps the current values.
    @Test
    void updateWithoutCodeOrActiveKeepsThem() {
        Campaign existing = new Campaign("CMP-1", "Old");
        when(campaignRepository.findById(5L)).thenReturn(Optional.of(existing));

        CampaignResponse response = service().update(5L,
                request(null, "New name", null, null, null), "staff1");

        assertEquals("CMP-1", response.code());
        assertTrue(response.active());
    }

    @Test
    void updateRefusesToChangeCode() {
        when(campaignRepository.findById(5L)).thenReturn(Optional.of(new Campaign("CMP-1", "Old")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service().update(5L, request("OTHER-CODE", "Name", null, null, null), "staff1"));

        assertEquals(400, status(ex));
        verify(campaignRepository, never()).save(any());
    }

    @Test
    void unknownCampaignIs404() {
        when(campaignRepository.findById(9L)).thenReturn(Optional.empty());

        assertEquals(404, status(assertThrows(ResponseStatusException.class,
                () -> service().get(9L))));
        assertEquals(404, status(assertThrows(ResponseStatusException.class,
                () -> service().update(9L, request(null, "Name", null, null, null), "staff1"))));
    }

    // active=null lists all; active=true lists only the active ones.
    @Test
    void listUsesTheActiveFilter() {
        when(campaignRepository.findAllByOrderByIdDesc())
                .thenReturn(List.of(new Campaign("A-1", "One"), new Campaign("B-2", "Two")));
        when(campaignRepository.findByActiveOrderByIdDesc(true))
                .thenReturn(List.of(new Campaign("A-1", "One")));

        assertEquals(2, service().list(null).size());
        assertEquals(1, service().list(true).size());
    }
}