package com.growthradar.outreach.entity;

import com.growthradar.common.entity.BaseEntity;
import com.growthradar.outreach.enums.OutreachChannel;
import com.growthradar.outreach.enums.OutreachStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "outreach")
public class Outreach extends BaseEntity {

    @Column(name = "business_id", nullable = false)
    private UUID businessId;

    @Column(name = "campaign_id", nullable = false)
    private UUID campaignId;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false)
    private OutreachChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private OutreachStatus status = OutreachStatus.QUEUED;

    @Column(name = "recipient_email")
    private String recipientEmail;

    @Column(name = "recipient_phone")
    private String recipientPhone;

    @Column(name = "subject")
    private String subject;

    @Column(name = "body", columnDefinition = "TEXT")
    private String body;

    @Column(name = "template_id")
    private String templateId;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "opened_at")
    private Instant openedAt;

    @Column(name = "replied_at")
    private Instant repliedAt;

    @Column(name = "follow_up_count")
    private Integer followUpCount = 0;

    @Column(name = "next_follow_up_at")
    private Instant nextFollowUpAt;
}
