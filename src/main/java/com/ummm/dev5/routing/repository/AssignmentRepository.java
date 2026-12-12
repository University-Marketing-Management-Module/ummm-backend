package com.ummm.dev5.routing.repository;

import com.ummm.dev5.routing.entity.Assignment;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for assignment. Used by AssignmentService. */
public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    /** The current assignment of one enquiry (there is at most one). */
    Optional<Assignment> findByRefNo(String refNo);
}