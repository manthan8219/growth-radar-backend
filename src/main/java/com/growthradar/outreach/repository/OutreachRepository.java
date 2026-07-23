package com.growthradar.outreach.repository;

import com.growthradar.outreach.entity.Outreach;
import com.growthradar.outreach.enums.OutreachStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface OutreachRepository extends JpaRepository<Outreach, UUID> {

    Page<Outreach> findByCampaignId(UUID campaignId, Pageable pageable);

    List<Outreach> findByStatus(OutreachStatus status);

    List<Outreach> findByStatusAndNextFollowUpAtBefore(OutreachStatus status, Instant now);

    long countByCampaignIdAndStatus(UUID campaignId, OutreachStatus status);
}
