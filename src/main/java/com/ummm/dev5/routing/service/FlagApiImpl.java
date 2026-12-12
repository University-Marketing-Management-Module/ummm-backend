package com.ummm.dev5.routing.service;

import com.ummm.dev5.routing.api.FlagApi;
import org.springframework.stereotype.Service;

/** Real implementation of the FlagApi contract. Only forwards to FlagService. Called by Dev2. ENQ-11. */
@Service
public class FlagApiImpl implements FlagApi {

    private final FlagService service;

    public FlagApiImpl(FlagService service) {
        this.service = service;
    }

    /** Called by Dev2 when two enquiries share contact details. Returns the flag id. */
    @Override
    public Long raise(String refNo, String otherRefNo, String reason) {
        return service.raise(refNo, otherRefNo, reason);
    }
}