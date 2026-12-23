package com.ummm.dev4.marketing.service;

import com.ummm.dev4.marketing.api.SourceApi;
import com.ummm.dev4.marketing.entity.Campaign;
import com.ummm.dev4.marketing.repository.CampaignRepository;
import com.ummm.shared.enums.SourceType;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

// SourceApi for other modules.
// sources(), campaigns() and campaign() are real. events() is still sample data until the event CRUD is built.
@Service
public class SourceApiImpl implements SourceApi {

    private final CampaignRepository campaignRepository;

    public SourceApiImpl(CampaignRepository campaignRepository) {
        this.campaignRepository = campaignRepository;
    }

    // The agreed enquiry sources, from the shared enum.
    @Override
    public List<String> sources() {
        return Arrays.stream(SourceType.values()).map(Enum::name).toList();
    }

    // Sample events (stub). TODO: read from the event table (event management story).
    @Override
    public List<EventDto> events() {
        return List.of(
                new EventDto(1L, "Sample Open Day"),
                new EventDto(2L, "Sample Education Fair"));
    }

    // Active campaigns, A to Z, for the enquiry form.
    @Override
    public List<CampaignDto> campaigns() {
        return campaignRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(c -> new CampaignDto(c.getCode(), c.getName()))
                .toList();
    }

    // Finds the campaign for a ?cmp= tracking code. Returns null if the code is
    // invalid, unknown, or the campaign is switched off.
    @Override
    public CampaignDto campaign(String code) {
        String clean = CampaignCode.normalize(code);
        if (clean == null) {
            return null;
        }
        return campaignRepository.findByCode(clean)
                .filter(Campaign::isActive)
                .map(c -> new CampaignDto(c.getCode(), c.getName()))
                .orElse(null);
    }
}