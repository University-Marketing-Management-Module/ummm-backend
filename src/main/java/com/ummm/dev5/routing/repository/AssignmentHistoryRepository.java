package com.ummm.dev5.routing.repository;

import com.ummm.dev5.routing.entity.AssignmentHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for assignment_history. Used by AssignmentService. */
public interface AssignmentHistoryRepository extends JpaRepository<AssignmentHistory, Long> {

    /** Every change of one enquiry, oldest first. */
    List<AssignmentHistory> findByRefNoOrderByIdAsc(String refNo);
}