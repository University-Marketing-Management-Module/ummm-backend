package com.ummm.dev5.routing.dto;

import com.ummm.dev5.routing.enums.GroupMemberRole;
import java.util.List;

/**
 * Workload of ONE staff member (counsellor or marketing officer), added up over all their groups. RTE-11, RTE-12.
 * Returned as a list by GET /workload.
 */
public record WorkloadResponse(
        Long staffId,
        String displayName,
        GroupMemberRole memberRole,
        List<Long> groupIds,         // groups the person belongs to (only the groups matching the filter when ?groupId= is used)
        int currentEnquiryCount,     // the counter that auto-assign compares
        int assignedCount,           // real number of enquiries found in the assignment table
        List<AssignedEnquiry> enquiries) {}   // those enquiries, newest first
// If currentEnquiryCount and assignedCount differ, the counter has drifted: show it to the manager or fix it.