package com.growthradar.business.service;

import com.growthradar.business.dto.BusinessResponse;
import com.growthradar.business.dto.BusinessSummary;
import com.growthradar.business.enums.BusinessStatus;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface BusinessService {

    Page<BusinessSummary> findAll(UUID campaignId, BusinessStatus status, int page, int size);

    BusinessResponse findById(UUID id);

    BusinessResponse updateStatus(UUID id, BusinessStatus newStatus);

    /**
     * Probes the business website, extracts signals, and transitions status to SCORED.
     * Synchronous — runs the HTTP probe in the calling thread (caller should be async-aware).
     */
    BusinessResponse audit(UUID id);

    /**
     * Queues async audits for all DISCOVERED/AUDITED businesses in the given campaign that have a website URL.
     * Returns the number of businesses submitted.
     */
    int auditAllByCampaign(UUID campaignId);
}
