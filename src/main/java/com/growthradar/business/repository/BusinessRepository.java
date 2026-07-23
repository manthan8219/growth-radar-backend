package com.growthradar.business.repository;

import com.growthradar.business.entity.Business;
import com.growthradar.business.enums.BusinessStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface BusinessRepository extends JpaRepository<Business, UUID> {

    Page<Business> findByCampaignId(UUID campaignId, Pageable pageable);

    Page<Business> findByCampaignIdAndStatus(UUID campaignId, BusinessStatus status, Pageable pageable);

    Page<Business> findByStatus(BusinessStatus status, Pageable pageable);

    long countByCampaignId(UUID campaignId);

    long countByCampaignIdAndStatus(UUID campaignId, BusinessStatus status);

    List<Business> findByCampaignIdAndStatusInAndWebsiteUrlIsNotNull(UUID campaignId, List<BusinessStatus> statuses);
}
