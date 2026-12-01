package com.ummm.dev5.routing.dto;

import com.ummm.dev5.routing.enums.GroupMemberRole;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * A staff member in a counsellor group. Marketing Managers can be added like any other staff.
 * memberRole is optional and defaults to COUNSELLOR.
 */
public record MemberRequest(
        @NotNull(message = "staffId is required") Long staffId,
        @Size(max = 150) String displayName,
        GroupMemberRole memberRole) {}