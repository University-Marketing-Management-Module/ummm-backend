package com.ummm.dev4.marketing.repository;

import com.ummm.dev4.marketing.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// Database operations for events.
@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    // Latest event date first.
    List<Event> findAllByOrderByEventDateDescIdDesc();
}