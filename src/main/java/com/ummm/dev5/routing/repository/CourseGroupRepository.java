package com.ummm.dev5.routing.repository;

import com.ummm.dev5.routing.entity.CourseGroup;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for course_group. Used by CourseGroupService and GroupService. */
public interface CourseGroupRepository extends JpaRepository<CourseGroup, Long> {
    List<CourseGroup> findAllByOrderByNameAsc();
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}