package com.ummm.dev1.identity.repository;

import com.ummm.dev1.identity.entity.ApplicationDraft;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ApplicationDraftRepository extends JpaRepository<ApplicationDraft, Long> {
    Optional<ApplicationDraft> findByRefNo(String refNo);

    /** Reference numbers of drafts that were not submitted and have not changed since the cutoff (used for reminders). */
    @Query("select d.refNo from ApplicationDraft d where d.submitted = false and d.updatedAt < :cutoff order by d.updatedAt")
    List<String> findUnsubmittedRefNosBefore(@Param("cutoff") Instant cutoff);
}