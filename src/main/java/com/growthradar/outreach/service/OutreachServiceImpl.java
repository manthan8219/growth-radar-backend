package com.growthradar.outreach.service;

import com.growthradar.common.util.PageRequestBuilder;
import com.growthradar.outreach.entity.Outreach;
import com.growthradar.outreach.enums.OutreachChannel;
import com.growthradar.outreach.enums.OutreachStatus;
import com.growthradar.outreach.exception.OutreachNotFoundException;
import com.growthradar.outreach.repository.OutreachRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Slf4j
@Service
@Transactional(readOnly = true)
public class OutreachServiceImpl implements OutreachService {

    private final OutreachRepository repository;
    private final Clock clock;

    public OutreachServiceImpl(OutreachRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public Outreach queue(UUID businessId, UUID campaignId, OutreachChannel channel,
                          String recipientEmail, String subject, String body) {
        Outreach outreach = new Outreach();
        outreach.setBusinessId(businessId);
        outreach.setCampaignId(campaignId);
        outreach.setChannel(channel);
        outreach.setStatus(OutreachStatus.QUEUED);
        outreach.setRecipientEmail(recipientEmail);
        outreach.setSubject(subject);
        outreach.setBody(body);
        outreach.setNextFollowUpAt(Instant.now(clock).plus(3, ChronoUnit.DAYS));
        log.info("Queued {} outreach for business {}", channel, businessId);
        return repository.save(outreach);
    }

    @Override
    public Page<Outreach> findAll(UUID campaignId, int page, int size) {
        var pageable = PageRequestBuilder.of(page, size);
        return (campaignId != null)
                ? repository.findByCampaignId(campaignId, pageable)
                : repository.findAll(pageable);
    }

    @Override
    public Outreach findById(UUID id) {
        return repository.findById(id).orElseThrow(() -> new OutreachNotFoundException(id));
    }
}
