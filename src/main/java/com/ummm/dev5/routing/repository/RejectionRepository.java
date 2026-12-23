package com.ummm.dev5.routing.repository;

import com.ummm.dev5.routing.entity.Rejection;
import com.ummm.dev5.routing.enums.RejectionEntityType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RejectionRepository extends JpaRepository<Rejection, Long> {

    /** True if this enquiry or application was already rejected. */
    boolean existsByRefNoAndEntityType(String refNo, RejectionEntityType entityType);
}