package com.ummm.dev5.routing.service;

import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.dto.CourseGroupLink;
import com.ummm.dev5.routing.dto.CourseRef;
import com.ummm.dev5.routing.dto.GroupRequest;
import com.ummm.dev5.routing.dto.GroupResponse;
import com.ummm.dev5.routing.dto.MemberRequest;
import com.ummm.dev5.routing.dto.MemberResponse;
import com.ummm.dev5.routing.entity.CounsellorGroup;
import com.ummm.dev5.routing.entity.GroupMember;
import com.ummm.dev5.routing.enums.GroupMemberRole;
import com.ummm.dev5.routing.repository.CounsellorGroupRepository;
import com.ummm.dev5.routing.repository.CourseGroupRepository;
import com.ummm.dev5.routing.repository.GroupMemberRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Business logic for counsellor groups (RTE-13). Called by CounsellorGroupController.
 * Rules: unique name; links to existing course groups; optional direct courses;
 * the same staff member may be in many groups (including Marketing Managers).
 */
@Service
public class GroupService {

    private static final String ENTITY = AuditEntity.COUNSELLOR_GROUP;

    private final CounsellorGroupRepository groups;
    private final GroupMemberRepository members;
    private final CourseGroupRepository courseGroups;
    private final AuditApi audit;

    public GroupService(CounsellorGroupRepository groups, GroupMemberRepository members,
                        CourseGroupRepository courseGroups, AuditApi audit) {
        this.groups = groups;
        this.members = members;
        this.courseGroups = courseGroups;
        this.audit = audit;
    }

    /** All groups with course groups and members, sorted by name. */
    @Transactional(readOnly = true)
    public List<GroupResponse> list() {
        List<CounsellorGroup> all = groups.findAllByOrderByNameAsc();
        if (all.isEmpty()) {
            return List.of();
        }
        List<Long> ids = all.stream().map(CounsellorGroup::getId).toList();
        Map<Long, List<GroupMember>> byGroup = members.findByGroupIdIn(ids).stream()
                .collect(Collectors.groupingBy(GroupMember::getGroupId));
        Map<Long, String> names = courseGroupNames(all);
        return all.stream()
                .map(g -> toResponse(g, byGroup.getOrDefault(g.getId(), List.of()), names))
                .toList();
    }

    /** Creates a group with its course groups, direct courses and members in one call. */
    @Transactional
    public GroupResponse create(GroupRequest req) {
        String name = req.name().trim();
        if (groups.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException("A group named '" + name + "' already exists");
        }
        CounsellorGroup g = new CounsellorGroup();
        g.setName(name);
        g.setActive(req.active() == null || req.active());
        applyCourses(g, req);                         // validates the course group ids
        CounsellorGroup saved = groups.save(g);
        if (req.members() != null) {
            syncMembers(saved.getId(), req.members());
        }

        audit.log(CurrentActor.name(), AuditAction.GROUP_CREATED, ENTITY, String.valueOf(saved.getId()),
                "name=" + saved.getName() + ", courseGroups=" + saved.getCourseGroupIds());
        return build(saved);
    }

    /** Changes name, active flag, course groups, direct courses and/or members. Fields left out stay unchanged. */
    @Transactional
    public GroupResponse update(Long id, GroupRequest req) {
        CounsellorGroup g = findGroup(id);
        String name = req.name().trim();
        if (groups.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new IllegalArgumentException("A group named '" + name + "' already exists");
        }
        g.setName(name);
        if (req.active() != null) {
            g.setActive(req.active());
        }
        applyCourses(g, req);
        g.setUpdatedAt(Instant.now());
        CounsellorGroup saved = groups.save(g);
        if (req.members() != null) {
            syncMembers(id, req.members());
        }

        audit.log(CurrentActor.name(), AuditAction.GROUP_UPDATED, ENTITY, String.valueOf(saved.getId()),
                "name=" + saved.getName() + ", active=" + saved.isActive() + ", courseGroups=" + saved.getCourseGroupIds());
        return build(saved);
    }

    /** Adds one staff member to a group (kept from the first version of T1). */
    @Transactional
    public GroupResponse addMember(Long groupId, MemberRequest req) {
        CounsellorGroup g = findGroup(groupId);
        if (members.existsByGroupIdAndStaffId(groupId, req.staffId())) {
            throw new IllegalArgumentException("Staff member " + req.staffId() + " is already in this group");
        }
        GroupMember m = new GroupMember();
        m.setGroupId(groupId);
        m.setStaffId(req.staffId());
        m.setDisplayName(clean(req.displayName()));
        m.setMemberRole(roleOf(req));
        members.save(m);

        audit.log(CurrentActor.name(), AuditAction.GROUP_MEMBER_ADDED, ENTITY, String.valueOf(groupId),
                "staffId=" + req.staffId() + ", role=" + roleOf(req));
        return build(g);
    }

    // ---------- helpers ----------

    private CounsellorGroup findGroup(Long id) {
        return groups.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found: " + id));
    }

    /** Sets course groups and direct courses when they were sent (null = unchanged). */
    private void applyCourses(CounsellorGroup g, GroupRequest req) {
        if (req.courseGroupIds() != null) {
            Set<Long> ids = new LinkedHashSet<>(req.courseGroupIds());
            if (courseGroups.findAllById(ids).size() != ids.size()) {
                throw new IllegalArgumentException("One or more course groups do not exist");
            }
            g.getCourseGroupIds().clear();
            g.getCourseGroupIds().addAll(ids);
        }
        if (req.directCourses() != null) {
            g.getDirectCourses().clear();
            g.getDirectCourses().addAll(CourseRef.toItems(req.directCourses()));
        }
    }

    /**
     * Makes the group's members exactly the requested list: adds new people, updates
     * existing ones (their enquiry counters are kept), removes people who are not listed.
     */
    private void syncMembers(Long groupId, List<MemberRequest> wanted) {
        Map<Long, GroupMember> existing = members.findByGroupIdOrderByIdAsc(groupId).stream()
                .collect(Collectors.toMap(GroupMember::getStaffId, m -> m, (a, b) -> a, LinkedHashMap::new));
        Set<Long> wantedIds = new HashSet<>();
        for (MemberRequest r : wanted) {
            wantedIds.add(r.staffId());
            GroupMember m = existing.get(r.staffId());
            if (m == null) {
                m = new GroupMember();
                m.setGroupId(groupId);
                m.setStaffId(r.staffId());
            }
            if (clean(r.displayName()) != null) {
                m.setDisplayName(clean(r.displayName()));
            }
            m.setMemberRole(roleOf(r));
            members.save(m);
        }
        existing.forEach((staffId, m) -> {
            if (!wantedIds.contains(staffId)) {
                members.delete(m);
            }
        });
    }

    private GroupResponse build(CounsellorGroup g) {
        return toResponse(g, members.findByGroupIdOrderByIdAsc(g.getId()), courseGroupNames(List.of(g)));
    }

    /** id -> name for every course group linked by the given groups (one query). */
    private Map<Long, String> courseGroupNames(Collection<CounsellorGroup> list) {
        Set<Long> ids = new HashSet<>();
        list.forEach(g -> ids.addAll(g.getCourseGroupIds()));
        Map<Long, String> names = new HashMap<>();
        if (!ids.isEmpty()) {
            courseGroups.findAllById(ids).forEach(cg -> names.put(cg.getId(), cg.getName()));
        }
        return names;
    }

    private static GroupResponse toResponse(CounsellorGroup g, List<GroupMember> memberList, Map<Long, String> names) {
        return new GroupResponse(g.getId(), g.getName(), g.isActive(),
                g.getCourseGroupIds().stream().map(id -> new CourseGroupLink(id, names.getOrDefault(id, "?"))).toList(),
                g.getDirectCourses().stream().map(CourseRef::from).toList(),
                memberList.stream().map(MemberResponse::from).toList());
    }

    private static GroupMemberRole roleOf(MemberRequest r) {
        return r.memberRole() == null ? GroupMemberRole.COUNSELLOR : r.memberRole();
    }

    private static String clean(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}