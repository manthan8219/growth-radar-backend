package com.growthradar.business.entity;

import com.growthradar.business.enums.BusinessStatus;
import com.growthradar.common.entity.BaseEntity;
import com.growthradar.common.enums.OpportunityTier;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "business")
public class Business extends BaseEntity {

    @Column(name = "campaign_id", nullable = false)
    private UUID campaignId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "category")
    private String category;

    @Column(name = "phone")
    private String phone;

    @Column(name = "email")
    private String email;

    @Column(name = "website_url")
    private String websiteUrl;

    @Column(name = "address")
    private String address;

    @Column(name = "city")
    private String city;

    @Column(name = "state")
    private String state;

    @Column(name = "country")
    private String country;

    @Column(name = "postal_code")
    private String postalCode;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "google_place_id")
    private String googlePlaceId;

    @Column(name = "google_rating")
    private Double googleRating;

    @Column(name = "review_count")
    private Integer reviewCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private BusinessStatus status = BusinessStatus.DISCOVERED;

    @Enumerated(EnumType.STRING)
    @Column(name = "opportunity_tier")
    private OpportunityTier opportunityTier;

    @Column(name = "opportunity_score")
    private Integer opportunityScore;

    @Column(name = "external_id")
    private String externalId;

    @Column(name = "source_provider")
    private String sourceProvider;

    // ── Audit fields ──────────────────────────────────────────────────────────

    /** Result of the website HTTP probe: LIVE, DEAD, TIMEOUT, NO_WEBSITE, ERROR. */
    @Column(name = "website_status", length = 20)
    private String websiteStatus;

    /** HTML &lt;title&gt; extracted during audit. */
    @Column(name = "website_title", length = 500)
    private String websiteTitle;

    @Column(name = "audited_at")
    private java.time.Instant auditedAt;

    // ── Audit signal fields ───────────────────────────────────────────────────────

    @Column(name = "https_enabled")
    private Boolean httpsEnabled;

    @Column(name = "has_meta_desc")
    private Boolean hasMetaDesc;

    @Column(name = "has_h1")
    private Boolean hasH1;

    @Column(name = "has_phone_on_site")
    private Boolean hasPhoneOnSite;

    @Column(name = "has_contact_form")
    private Boolean hasContactForm;

    @Column(name = "has_analytics")
    private Boolean hasAnalytics;

    @Column(name = "social_links", length = 500)
    private String socialLinks;

    @Column(name = "cms_platform", length = 100)
    private String cmsPlatform;

    @Column(name = "audit_summary", columnDefinition = "TEXT")
    private String auditSummary;

    @Column(name = "audit_issues", columnDefinition = "TEXT")
    private String auditIssues;
}
