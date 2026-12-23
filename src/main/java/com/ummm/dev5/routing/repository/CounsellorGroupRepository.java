package com.ummm.dev5.routing.repository;

import com.ummm.dev5.routing.entity.CounsellorGroup;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Database access for counsellor_group. Used by GroupService, CourseGroupService and AssignmentService. */
public interface CounsellorGroupRepository extends JpaRepository<CounsellorGroup, Long> {

    List<CounsellorGroup> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    /** Only active groups get new enquiries. Used by AssignmentService (T2). */
    List<CounsellorGroup> findByActiveTrue();

    /** How many counsellor groups link to this course group? Used to block deleting a group in use. */
    @Query("select count(g) from CounsellorGroup g join g.courseGroupIds c where c = :courseGroupId")
    long countUsingCourseGroup(@Param("courseGroupId") Long courseGroupId);
}