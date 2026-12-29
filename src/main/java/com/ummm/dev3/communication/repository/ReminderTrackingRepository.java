package com.ummm.dev3.communication.repository;

import com.ummm.dev3.communication.entity.ReminderTracking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReminderTrackingRepository extends JpaRepository<ReminderTracking, Long> {

    Optional<ReminderTracking> findByRefNoAndType(String refNo, String type);

    List<ReminderTracking> findByTypeAndClosedFalse(String type);
}
