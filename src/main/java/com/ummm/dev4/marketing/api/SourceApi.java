package com.ummm.dev4.marketing.api;
import java.util.*;
import java.time.Instant;
import com.ummm.shared.response.PageResponse;

/** Owner: Dev4 (marketing). Cross-module contract - see docs/API_CONTRACT.md. Other modules may use ONLY this package. Stub: replace with real behaviour in *ApiImpl. */
public interface SourceApi {
    record EventDto(Long id, String name) {}
    record CampaignDto(String code, String name) {}
    List<String> sources();
    List<EventDto> events();
    /** Active campaigns, A to Z, for the enquiry form dropdown. */
    List<CampaignDto> campaigns();
    CampaignDto campaign(String code);
}