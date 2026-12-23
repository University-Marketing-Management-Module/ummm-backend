package com.ummm.dev5.routing.dto;

import com.ummm.dev5.routing.enums.AssignmentType;
import java.time.Instant;

/** One enquiry that a counsellor currently holds. Part of WorkloadResponse. RTE-12. */
public record AssignedEnquiry(
        String refNo,                  // Dev2's enquiry reference, e.g. ENQ-1042
        AssignmentType assignmentType, // AUTOMATIC or MANUAL: how the person got it
        String assignedBy,             // "system" or the staff username who assigned it
        Instant assignedAt) {}         // when the assignment was last changed