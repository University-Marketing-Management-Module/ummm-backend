package com.ummm.dev4.application.api;
import java.util.*;
import java.time.Instant;
import com.ummm.shared.response.PageResponse;

/** Owner: Dev4 (application). Cross-module contract - see docs/API_CONTRACT.md. Other modules may use ONLY this package. Stub: replace with real behaviour in *ApiImpl. */
public interface ApplicationApi {
    record ApplicationDto(Long id, String refNo, String status, String documentStatus) {}
    ApplicationDto get(Long applicationId);
    ApplicationDto byRefNo(String refNo);
    void updateStatus(Long applicationId, String status);
    PageResponse<ApplicationDto> reviewQueue(int page, int size);

    /** Proves the caller owns this application with a link token or an OTP token. Throws 401 if not. */
    void requireAccess(Long applicationId, String linkToken, String otpToken);
}
