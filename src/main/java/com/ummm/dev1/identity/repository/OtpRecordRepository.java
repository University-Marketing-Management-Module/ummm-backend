package com.ummm.dev1.identity.repository;

import com.ummm.dev1.identity.entity.OtpRecord;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OtpRecordRepository extends JpaRepository<OtpRecord, Long> {
    Optional<OtpRecord> findFirstByChannelAndTargetAndPurposeOrderByCreatedAtDescIdDesc(String channel, String target, String purpose);

    /** Sends to this target since the given time, not counting codes that were never delivered. */
    long countByChannelAndTargetAndCreatedAtAfterAndStatusNot(String channel, String target, Instant since, String status);

    /** The codes that can still be verified, newest first, locked so two requests cannot both use the same code. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from OtpRecord r where r.channel = :channel and r.target = :target and r.purpose = :purpose "
            + "and r.status = 'PENDING' order by r.createdAt desc, r.id desc")
    List<OtpRecord> lockPending(@Param("channel") String channel, @Param("target") String target, @Param("purpose") String purpose);

    void deleteByCreatedAtBefore(Instant cutoff);
}