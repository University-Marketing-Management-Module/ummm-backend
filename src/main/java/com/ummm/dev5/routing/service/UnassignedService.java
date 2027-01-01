package com.ummm.dev5.routing.service;

import com.ummm.dev2.enquiry.api.EnquiryApi;
import com.ummm.dev5.routing.api.AssignmentApi;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/** Enquiries that asked for a counsellor but have none. Used by the Workload screen. */
@Service
public class UnassignedService {
    private final EnquiryApi enquiries;
    private final AssignmentApi assignments;

    public UnassignedService(EnquiryApi enquiries, AssignmentApi assignments) {
        this.enquiries = enquiries;
        this.assignments = assignments;
    }

    public List<EnquiryApi.EnquiryDto> list() {
        var filter = Map.of("entryPath", "NEED_COUNSELLOR", "status", "NEW");
        return enquiries.search(filter, 0, 1000).content().stream()
                // Manual assignment leaves the status as NEW, so also check the assignee
                .filter(e -> assignments.getAssignee(e.refNo()) == null)
                .toList();
    }
}