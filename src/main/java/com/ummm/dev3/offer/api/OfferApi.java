package com.ummm.dev3.offer.api;
import java.util.*;
import java.time.Instant;
import com.ummm.shared.response.PageResponse;

/** Owner: Dev3 (offer). Cross-module contract - see docs/API_CONTRACT.md. Other modules may use ONLY this package. Stub: replace with real behaviour in *ApiImpl. */
public interface OfferApi {
    record OfferDto(Long applicationId, String status, Map<String,Object> details) {}
    OfferDto getByApplication(Long applicationId);
}
