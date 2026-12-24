package com.ummm.dev4.marketing.repository;

import com.ummm.dev4.marketing.entity.Campaign;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// Database operations for campaigns.
@Repository
public interface CampaignRepository extends JpaRepository<Campaign, Long> {

    Optional<Campaign> findByCode(String code);

    boolean existsByCode(String code);

    // Newest first.
    List<Campaign> findAllByOrderByIdDesc();

    List<Campaign> findByActiveOrderByIdDesc(boolean active);

    // Active campaigns A to Z, for dropdown lists.
    List<Campaign> findByActiveTrueOrderByNameAsc();
}