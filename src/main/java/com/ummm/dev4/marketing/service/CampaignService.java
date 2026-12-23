package com.ummm.dev4.marketing.service;

import com.ummm.dev4.marketing.dto.CampaignRequest;
import com.ummm.dev4.marketing.dto.CampaignResponse;
import com.ummm.dev4.marketing.entity.Campaign;
import com.ummm.dev4.marketing.repository.CampaignRepository;
import com.ummm.dev5.audit.api.AuditApi;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// Campaign management for marketing staff (SRS 1.3, FR-ENQ-06).
// There is no delete: a campaign that is no longer used is switched off (active = false).
@Service
public class CampaignService {

    private static final String CODE_RULE = "The campaign code must be 3 to 30 characters: "
            + "letters, digits and '-', and it cannot start or end with '-'.";

    private final CampaignRepository campaignRepository;
    private final AuditApi auditApi;

    public CampaignService(CampaignRepository campaignRepository, AuditApi auditApi) {
        this.campaignRepository = campaignRepository;
        this.auditApi = auditApi;
    }

    // All campaigns, newest first. active = true or false filters; null returns all.
    @Transactional(readOnly = true)
    public List<CampaignResponse> list(Boolean active) {
        List<Campaign> campaigns = active == null
                ? campaignRepository.findAllByOrderByIdDesc()
                : campaignRepository.findByActiveOrderByIdDesc(active);
        return campaigns.stream().map(CampaignService::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CampaignResponse get(Long id) {
        return toResponse(find(id));
    }

    // Creates a campaign. If staff give a code it is cleaned (trimmed, upper case) and must be
    // unique. If the code is left blank, one is generated from the name.
    @Transactional
    public CampaignResponse create(CampaignRequest request, String actor) {
        String name = requiredName(request);
        checkDates(request);

        String code;
        if (request.code() == null || request.code().isBlank()) {
            code = generateUniqueCode(name);
        } else {
            code = CampaignCode.normalize(request.code());
            if (code == null) {
                throw bad(CODE_RULE);
            }
            if (campaignRepository.existsByCode(code)) {
                throw codeInUse();
            }
        }

        Campaign campaign = new Campaign(code, name);
        campaign.setDescription(clean(request.description()));
        campaign.setStartDate(request.startDate());
        campaign.setEndDate(request.endDate());
        if (request.active() != null) {
            campaign.setActive(request.active());
        }

        try {
            campaignRepository.save(campaign);
        } catch (DataIntegrityViolationException e) {
            // Two staff members created the same code at the same moment.
            throw codeInUse();
        }

        auditApi.log(actor, "CAMPAIGN_CREATED", "CAMPAIGN", campaign.getCode(),
                "Campaign created: " + campaign.getName());
        return toResponse(campaign);
    }

    // Edits a campaign. The tracking code never changes, because links with it are already shared.
    @Transactional
    public CampaignResponse update(Long id, CampaignRequest request, String actor) {
        Campaign campaign = find(id);

        boolean codeSent = request.code() != null && !request.code().isBlank();
        if (codeSent && !campaign.getCode().equals(CampaignCode.normalize(request.code()))) {
            throw bad("The tracking code cannot be changed after the campaign is created.");
        }
        String name = requiredName(request);
        checkDates(request);

        campaign.setName(name);
        campaign.setDescription(clean(request.description()));
        campaign.setStartDate(request.startDate());
        campaign.setEndDate(request.endDate());
        if (request.active() != null) {
            campaign.setActive(request.active());
        }
        campaignRepository.save(campaign);

        auditApi.log(actor, "CAMPAIGN_UPDATED", "CAMPAIGN", campaign.getCode(),
                "Campaign updated: " + campaign.getName());
        return toResponse(campaign);
    }

    // OPEN-DAY-2027, then OPEN-DAY-2027-2, OPEN-DAY-2027-3 ... until a free code is found.
    private String generateUniqueCode(String name) {
        String base = CampaignCode.fromName(name);
        String candidate = base;
        for (int n = 2; campaignRepository.existsByCode(candidate); n++) {
            if (n > 1000) {
                throw codeInUse();
            }
            candidate = base + "-" + n;
        }
        return candidate;
    }

    private Campaign find(Long id) {
        return campaignRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found."));
    }

    private static String requiredName(CampaignRequest request) {
        String name = clean(request.name());
        if (name == null) {
            throw bad("The campaign name is required.");
        }
        return name;
    }

    // The end date cannot be before the start date.
    private static void checkDates(CampaignRequest request) {
        if (request.startDate() != null && request.endDate() != null
                && request.endDate().isBefore(request.startDate())) {
            throw bad("The end date cannot be before the start date.");
        }
    }

    private static CampaignResponse toResponse(Campaign c) {
        return new CampaignResponse(c.getId(), c.getCode(), c.getName(), c.getDescription(),
                c.getStartDate(), c.getEndDate(), c.isActive());
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static ResponseStatusException codeInUse() {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "A campaign with this code already exists.");
    }
}