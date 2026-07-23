package com.growthradar.campaign.repository;

import com.growthradar.campaign.domain.Campaign;
import com.growthradar.campaign.domain.CampaignStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Persistence port for the Campaign aggregate.
 *
 * <p>Only exposes queries required by the application layer.
 * No business logic lives here — this is pure data access.
 */
@Repository
public interface CampaignRepository extends JpaRepository<Campaign, UUID> {

    /**
     * Finds all campaigns in a given lifecycle state.
     * Used by the workflow module to poll for campaigns ready to process.
     */
    List<Campaign> findByStatus(CampaignStatus status);

    /**
     * Checks whether a campaign with the given name already exists (case-insensitive).
     * Used for uniqueness validation.
     */
    boolean existsByNameIgnoreCase(String name);

    /**
     * Atomically adds {@code count} to the campaign's {@code discoveredCount}.
     * Called by the discovery service after all providers complete.
     */
    @Modifying
    @Transactional
    @Query("UPDATE Campaign c SET c.discoveredCount = c.discoveredCount + :count WHERE c.id = :id")
    void addDiscoveredCount(@Param("id") UUID id, @Param("count") int count);

    /**
     * Atomically increments the campaign's {@code auditedCount} by one.
     * Called by the audit service after each business audit completes.
     */
    @Modifying
    @Transactional
    @Query("UPDATE Campaign c SET c.auditedCount = c.auditedCount + 1 WHERE c.id = :id")
    void incrementAuditedCount(@Param("id") UUID id);
}
