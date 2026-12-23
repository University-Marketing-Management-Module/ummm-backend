package com.ummm.dev5.routing.service;

import com.ummm.dev5.audit.api.AuditApi;
import com.ummm.dev5.routing.dto.AssignmentHistoryResponse;
import com.ummm.dev5.routing.dto.AssignmentResponse;
import com.ummm.dev5.routing.entity.Assignment;
import com.ummm.dev5.routing.entity.AssignmentHistory;
import com.ummm.dev5.routing.entity.CounsellorGroup;
import com.ummm.dev5.routing.entity.CourseGroup;
import com.ummm.dev5.routing.entity.CourseItem;
import com.ummm.dev5.routing.entity.GroupMember;
import com.ummm.dev5.routing.enums.AssignmentType;
import com.ummm.dev5.routing.enums.GroupMemberRole;
import com.ummm.dev5.routing.repository.AssignmentHistoryRepository;
import com.ummm.dev5.routing.repository.AssignmentRepository;
import com.ummm.dev5.routing.repository.CounsellorGroupRepository;
import com.ummm.dev5.routing.repository.CourseGroupRepository;
import com.ummm.dev5.routing.repository.GroupMemberRepository;
import com.ummm.shared.events.Events;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Automatic assignment of enquiries to counsellors (T2), manual override (T3) and the assignment history (T5).
 * Callers: AssignmentApiImpl (used by Dev2 when a visitor chooses "I need a counsellor") and AssignmentController.
 * Auto rule: find the active counsellor groups that handle the programme, then give the enquiry to the
 * active COUNSELLOR with the fewest current enquiries (ties: lowest staff id). RTE-01, RTE-02, RTE-14.
 * Manual rule: the Marketing Head picks the person and must give a reason. RTE-03.
 */
@Service
public class AssignmentService {

    private static final String ENTITY = AuditEntity.ENQUIRY;
    private static final String SYSTEM = CurrentActor.SYSTEM;   // actor name for automatic actions

    private final AssignmentRepository assignments;
    private final AssignmentHistoryRepository historyRepo;
    private final CounsellorGroupRepository counsellorGroups;
    private final CourseGroupRepository courseGroups;
    private final GroupMemberRepository members;
    private final AuditApi audit;
    private final ApplicationEventPublisher events;

    public AssignmentService(AssignmentRepository assignments, AssignmentHistoryRepository historyRepo,
                             CounsellorGroupRepository counsellorGroups, CourseGroupRepository courseGroups,
                             GroupMemberRepository members, AuditApi audit, ApplicationEventPublisher events) {
        this.assignments = assignments;
        this.historyRepo = historyRepo;
        this.counsellorGroups = counsellorGroups;
        this.courseGroups = courseGroups;
        this.members = members;
        this.audit = audit;
        this.events = events;
    }

    /**
     * Assigns an enquiry to the least-busy counsellor of the programme. RTE-01, RTE-02.
     * - Already assigned: returns the existing counsellor (safe to call twice).
     * - Nobody handles the programme: returns null, writes an audit row, publishes nothing.
     * - Otherwise: saves the assignment and a history row, adds 1 to the workload,
     *   audits, publishes EnquiryAssigned (Dev3 listens) and returns the counsellor's staff id.
     */
    @Transactional
    public Long autoAssign(String refNo, String programmeCode) {
        String ref = requireText(refNo, "refNo");
        String programme = requireText(programmeCode, "programmeCode");

        Optional<Assignment> existing = assignments.findByRefNo(ref);
        if (existing.isPresent()) {
            return existing.get().getCounsellorId();
        }

        GroupMember chosen = pickLeastLoaded(programme);
        if (chosen == null) {
            audit.log(SYSTEM, AuditAction.ENQUIRY_UNASSIGNED, ENTITY, ref,
                    "No active counsellor handles programme '" + programme + "'");
            return null;
        }

        Assignment a = new Assignment();
        a.setRefNo(ref);
        a.setCounsellorId(chosen.getStaffId());
        a.setGroupId(chosen.getGroupId());
        a.setAssignmentType(AssignmentType.AUTOMATIC);
        a.setAssignedBy(SYSTEM);
        assignments.save(a);

        AssignmentHistory h = new AssignmentHistory();   // first assignment: no old counsellor
        h.setRefNo(ref);
        h.setOldCounsellorId(null);
        h.setNewCounsellorId(chosen.getStaffId());
        h.setChangeType(AssignmentType.AUTOMATIC);
        h.setChangedBy(SYSTEM);
        historyRepo.save(h);

        members.incrementWorkload(chosen.getStaffId());

        audit.log(SYSTEM, AuditAction.ENQUIRY_AUTO_ASSIGNED, ENTITY, ref,
                "counsellorId=" + chosen.getStaffId() + ", groupId=" + chosen.getGroupId() + ", programme=" + programme);
        events.publishEvent(new Events.EnquiryAssigned(ref, chosen.getStaffId()));
        return chosen.getStaffId();
    }

    /**
     * NEW (T3) Manual override: the Marketing Head gives an enquiry to a chosen person. RTE-03.
     * Called by AssignmentController (PUT /assignments/{refNo}, needs ASSIGN_OVERRIDE).
     * Works in two situations:
     *   1. The enquiry already has a counsellor  -> it is MOVED (old person's workload -1, new person's +1,
     *      Reassigned event).
     *   2. The enquiry has nobody yet (for example auto-assign found no matching group) -> it is assigned
     *      for the first time (new person's workload +1, EnquiryAssigned event).
     * Rules (each breaks with IllegalArgumentException = HTTP 400):
     *   - reason is mandatory;
     *   - the new person must be an ACTIVE member of at least one counsellor group
     *     (a counsellor OR a marketing officer: the Marketing Head may choose either);
     *   - the new person must not already be the assignee.
     * Every change is saved in assignment_history (type MANUAL, with the reason) and in the audit log.
     */
    @Transactional
    public AssignmentResponse reassign(String refNo, Long newCounsellorId, String reason) {
        String ref = requireText(refNo, "refNo");
        if (newCounsellorId == null) {
            throw new IllegalArgumentException("counsellorId is required");
        }
        String why = requireText(reason, "reason");               // mandatory for manual changes

        // The chosen person must exist as an active group member (we have no other staff list inside this module)
        List<GroupMember> memberships = members.findByStaffIdAndActiveTrueOrderByIdAsc(newCounsellorId);
        if (memberships.isEmpty()) {
            throw new IllegalArgumentException(
                    "Staff member " + newCounsellorId + " is not an active member of any counsellor group");
        }

        String actor = CurrentActor.name();                        // logged-in staff username (or "system" in tests)
        Optional<Assignment> existing = assignments.findByRefNo(ref);
        Long oldCounsellorId = existing.map(Assignment::getCounsellorId).orElse(null);   // null = not assigned yet

        if (newCounsellorId.equals(oldCounsellorId)) {
            throw new IllegalArgumentException("Enquiry " + ref + " is already assigned to staff member " + newCounsellorId);
        }

        // Update the current assignment, or create one when the enquiry had nobody
        Assignment a = existing.orElseGet(Assignment::new);
        a.setRefNo(ref);
        a.setCounsellorId(newCounsellorId);
        a.setGroupId(chooseGroup(existing, memberships));
        a.setAssignmentType(AssignmentType.MANUAL);
        a.setAssignedBy(actor);
        a.setUpdatedAt(Instant.now());
        assignments.save(a);

        // History row (never edited or deleted afterwards). RTE-14
        AssignmentHistory h = new AssignmentHistory();
        h.setRefNo(ref);
        h.setOldCounsellorId(oldCounsellorId);
        h.setNewCounsellorId(newCounsellorId);
        h.setChangeType(AssignmentType.MANUAL);
        h.setChangedBy(actor);
        h.setReason(why);
        historyRepo.save(h);

        // Workload counters: the old person has one enquiry less, the new person one more
        if (oldCounsellorId != null) {
            members.decrementWorkload(oldCounsellorId);
        }
        members.incrementWorkload(newCounsellorId);

        // Audit + event (Dev3 listens to both events to notify people)
        if (oldCounsellorId == null) {
            audit.log(actor, AuditAction.ENQUIRY_MANUALLY_ASSIGNED, ENTITY, ref,
                    "counsellorId=" + newCounsellorId + ", reason=" + why);
            events.publishEvent(new Events.EnquiryAssigned(ref, newCounsellorId));
        } else {
            audit.log(actor, AuditAction.ENQUIRY_REASSIGNED, ENTITY, ref,
                    "from=" + oldCounsellorId + ", to=" + newCounsellorId + ", reason=" + why);
            events.publishEvent(new Events.Reassigned(ref, oldCounsellorId, newCounsellorId));
        }
        return AssignmentResponse.from(a);
    }

    /** Staff id of the counsellor who has this enquiry, or null when it is not assigned. */
    @Transactional(readOnly = true)
    public Long getAssignee(String refNo) {
        return assignments.findByRefNo(requireText(refNo, "refNo"))
                .map(Assignment::getCounsellorId)
                .orElse(null);
    }

    /** All assignment changes of one enquiry, oldest first. Used by GET /assignments/{refNo}/history. RTE-14. */
    @Transactional(readOnly = true)
    public List<AssignmentHistoryResponse> history(String refNo) {
        return historyRepo.findByRefNoOrderByIdAsc(requireText(refNo, "refNo")).stream()
                .map(AssignmentHistoryResponse::from)
                .toList();
    }

    // ---------- helpers ----------

    /**
     * NEW (T3): which counsellor group to store on the assignment after a manual change.
     * Keep the current group when the new person is also in it, otherwise use the first group they belong to.
     */
    private static Long chooseGroup(Optional<Assignment> existing, List<GroupMember> memberships) {
        Long currentGroup = existing.map(Assignment::getGroupId).orElse(null);
        if (currentGroup != null && memberships.stream().anyMatch(m -> currentGroup.equals(m.getGroupId()))) {
            return currentGroup;
        }
        return memberships.get(0).getGroupId();
    }

    /** Finds the group members who may get this programme and returns the one with the lowest workload. */
    private GroupMember pickLeastLoaded(String programme) {
        // 1. active course groups that contain the programme
        Set<Long> matchingCourseGroups = courseGroups.findByActiveTrue().stream()
                .filter(cg -> cg.getCourses().stream().anyMatch(c -> matches(c, programme)))
                .map(CourseGroup::getId)
                .collect(Collectors.toSet());

        // 2. active counsellor groups that link one of those course groups, or pick the course directly
        List<Long> groupIds = counsellorGroups.findByActiveTrue().stream()
                .filter(g -> g.getCourseGroupIds().stream().anyMatch(matchingCourseGroups::contains)
                        || g.getDirectCourses().stream().anyMatch(c -> matches(c, programme)))
                .map(CounsellorGroup::getId)
                .toList();
        if (groupIds.isEmpty()) {
            return null;
        }

        // 3. active counsellors of those groups (marketing officers are not auto-assigned), fewest enquiries first
        return members.findByGroupIdInAndActiveTrueAndMemberRole(groupIds, GroupMemberRole.COUNSELLOR).stream()
                .min(Comparator.comparingInt(GroupMember::getCurrentEnquiryCount).thenComparing(GroupMember::getStaffId))
                .orElse(null);
    }

    /** The programme may arrive as a course code, a course id or a course name (Dev2 must agree which). */
    private static boolean matches(CourseItem c, String programme) {
        return programme.equalsIgnoreCase(Objects.toString(c.getCourseCode(), ""))
                || programme.equalsIgnoreCase(Objects.toString(c.getCourseId(), ""))
                || programme.equalsIgnoreCase(Objects.toString(c.getCourseName(), ""));
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }
}