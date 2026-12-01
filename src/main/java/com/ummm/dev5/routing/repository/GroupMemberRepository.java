package com.ummm.dev5.routing.repository;

import com.ummm.dev5.routing.entity.GroupMember;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for group_member. Used by GroupService. */
public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {

    /** Members of one group, in the order they were added. */
    List<GroupMember> findByGroupIdOrderByIdAsc(Long groupId);

    /** Members of many groups at once (avoids one query per group on the list screen). */
    List<GroupMember> findByGroupIdIn(Collection<Long> groupIds);

    /** Is this person already in this group? */
    boolean existsByGroupIdAndStaffId(Long groupId, Long staffId);
}