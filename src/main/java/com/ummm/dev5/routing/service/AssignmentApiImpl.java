package com.ummm.dev5.routing.service;

import com.ummm.dev5.routing.api.AssignmentApi;
import org.springframework.stereotype.Service;

/**
 * Real implementation of the AssignmentApi contract that Dev2 (and others) call.
 * It only forwards to AssignmentService. Do not change the method signatures without telling every caller.
 * RTE-01, RTE-02.
 */
@Service
public class AssignmentApiImpl implements AssignmentApi {

    private final AssignmentService service;

    public AssignmentApiImpl(AssignmentService service) {
        this.service = service;
    }

    /** Called by Dev2 for "I need a counsellor" enquiries. Returns the counsellor's staff id, or null if nobody handles the programme. */
    @Override
    public Long autoAssign(String refNo, String programmeCode) {
        return service.autoAssign(refNo, programmeCode);
    }

    /** Returns the counsellor's staff id, or null when the enquiry is not assigned yet. */
    @Override
    public Long getAssignee(String refNo) {
        return service.getAssignee(refNo);
    }
}