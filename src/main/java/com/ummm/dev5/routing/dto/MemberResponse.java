package com.ummm.dev5.routing.dto;

import com.ummm.dev5.routing.entity.GroupMember;
import com.ummm.dev5.routing.enums.GroupMemberRole;

/** One group member inside a GroupResponse. RTE-13. */
public record MemberResponse(
        Long id,
        Long staffId,
        String displayName,
        GroupMemberRole memberRole,
        boolean active,
        int currentEnquiryCount) {

    /** Converts an entity to its response shape. */
    public static MemberResponse from(GroupMember m) {
        return new MemberResponse(m.getId(), m.getStaffId(), m.getDisplayName(),
                m.getMemberRole(), m.isActive(), m.getCurrentEnquiryCount());
    }
}