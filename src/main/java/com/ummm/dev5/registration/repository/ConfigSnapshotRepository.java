package com.ummm.dev5.registration.repository;

import com.ummm.dev5.registration.entity.ConfigSnapshot;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfigSnapshotRepository extends JpaRepository<ConfigSnapshot, Long> {
    Optional<ConfigSnapshot> findByCourseId(String courseId);
}