package com.growthradar.outreach.service;

import com.growthradar.outreach.entity.Outreach;
import com.growthradar.outreach.enums.OutreachChannel;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface OutreachService {

    Outreach queue(UUID businessId, UUID campaignId, OutreachChannel channel,
                   String recipientEmail, String subject, String body);

    Page<Outreach> findAll(UUID campaignId, int page, int size);

    Outreach findById(UUID id);
}
