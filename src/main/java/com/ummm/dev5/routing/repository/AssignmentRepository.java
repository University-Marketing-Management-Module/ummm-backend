package com.ummm.dev5.routing.repository;

import com.ummm.dev5.routing.entity.Assignment;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for assignment. Used by AssignmentService and WorkloadService. */
public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    /** The current assignment of one enquiry (there is at most one). */
    Optional<Assignment> findByRefNo(String refNo);

    /**
     * NEW (T4): all enquiries currently held by ANY of the given staff members, in ONE query.
     * The workload view calls this once and splits the rows per person in memory,
     * instead of asking the database once per counsellor.
     */
    List<Assignment> findByCounsellorIdIn(Collection<Long> counsellorIds);
}