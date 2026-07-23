-- GrowthRadar Initial Schema
-- V1: Create all core tables

-- ============================================================
-- CAMPAIGN
-- ============================================================
CREATE TABLE campaign (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    status      VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    discovery_provider VARCHAR(30) NOT NULL DEFAULT 'MOCK',
    max_businesses     INTEGER     NOT NULL DEFAULT 100,
    discovered_count   INTEGER     NOT NULL DEFAULT 0,
    audited_count      INTEGER     NOT NULL DEFAULT 0,
    scored_count       INTEGER     NOT NULL DEFAULT 0,
    workflow_id        VARCHAR(255),
    started_at         TIMESTAMP WITH TIME ZONE,
    completed_at       TIMESTAMP WITH TIME ZONE,
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE TABLE campaign_keywords (
    campaign_id UUID        NOT NULL REFERENCES campaign(id) ON DELETE CASCADE,
    keyword     VARCHAR(100) NOT NULL
);

CREATE TABLE campaign_locations (
    campaign_id UUID        NOT NULL REFERENCES campaign(id) ON DELETE CASCADE,
    location    VARCHAR(255) NOT NULL
);

CREATE INDEX idx_campaign_status ON campaign(status);
CREATE INDEX idx_campaign_created_at ON campaign(created_at DESC);

-- ============================================================
-- BUSINESS
-- ============================================================
CREATE TABLE business (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    campaign_id      UUID         NOT NULL REFERENCES campaign(id) ON DELETE CASCADE,
    name             VARCHAR(255) NOT NULL,
    category         VARCHAR(100),
    phone            VARCHAR(50),
    email            VARCHAR(255),
    website_url      VARCHAR(2048),
    address          VARCHAR(255),
    city             VARCHAR(100),
    state            VARCHAR(100),
    country          VARCHAR(100),
    postal_code      VARCHAR(20),
    latitude         DOUBLE PRECISION,
    longitude        DOUBLE PRECISION,
    google_place_id  VARCHAR(255),
    google_rating    DOUBLE PRECISION,
    review_count     INTEGER,
    status           VARCHAR(30)  NOT NULL DEFAULT 'DISCOVERED',
    opportunity_tier VARCHAR(20),
    opportunity_score INTEGER,
    external_id      VARCHAR(255),
    source_provider  VARCHAR(50),
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE INDEX idx_business_campaign_id ON business(campaign_id);
CREATE INDEX idx_business_status ON business(status);
CREATE INDEX idx_business_opportunity_tier ON business(opportunity_tier);
CREATE INDEX idx_business_opportunity_score ON business(opportunity_score DESC);

-- ============================================================
-- WEBSITE AUDIT
-- ============================================================
CREATE TABLE website_audit (
    id                  UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id         UUID         NOT NULL REFERENCES business(id) ON DELETE CASCADE,
    campaign_id         UUID         NOT NULL REFERENCES campaign(id) ON DELETE CASCADE,
    website_url         VARCHAR(2048) NOT NULL,
    status              VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    page_load_time_ms   BIGINT,
    time_to_first_byte_ms BIGINT,
    performance_score   INTEGER,
    has_meta_title      BOOLEAN,
    has_meta_description BOOLEAN,
    has_h1_tag          BOOLEAN,
    seo_score           INTEGER,
    is_mobile_friendly  BOOLEAN,
    has_ssl             BOOLEAN,
    has_contact_form    BOOLEAN,
    has_phone_number    BOOLEAN,
    cms_platform        VARCHAR(100),
    has_analytics       BOOLEAN,
    has_chat_widget     BOOLEAN,
    raw_html_snippet    TEXT,
    error_message       TEXT,
    audited_at          TIMESTAMP WITH TIME ZONE,
    audit_duration_ms   BIGINT,
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX idx_audit_business_id ON website_audit(business_id);
CREATE INDEX idx_audit_campaign_id ON website_audit(campaign_id);
CREATE INDEX idx_audit_status ON website_audit(status);

-- ============================================================
-- REPORT
-- ============================================================
CREATE TABLE report (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id    UUID         NOT NULL REFERENCES business(id) ON DELETE CASCADE,
    campaign_id    UUID         NOT NULL REFERENCES campaign(id) ON DELETE CASCADE,
    audit_id       UUID         REFERENCES website_audit(id),
    format         VARCHAR(10)  NOT NULL,
    status         VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    file_path      VARCHAR(1024),
    file_size_bytes BIGINT,
    download_url   VARCHAR(2048),
    generated_at   TIMESTAMP WITH TIME ZONE,
    expires_at     TIMESTAMP WITH TIME ZONE,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE INDEX idx_report_business_id ON report(business_id);
CREATE INDEX idx_report_campaign_id ON report(campaign_id);
CREATE INDEX idx_report_status ON report(status);

-- ============================================================
-- OUTREACH
-- ============================================================
CREATE TABLE outreach (
    id                  UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id         UUID         NOT NULL REFERENCES business(id) ON DELETE CASCADE,
    campaign_id         UUID         NOT NULL REFERENCES campaign(id) ON DELETE CASCADE,
    channel             VARCHAR(20)  NOT NULL,
    status              VARCHAR(20)  NOT NULL DEFAULT 'QUEUED',
    recipient_email     VARCHAR(255),
    recipient_phone     VARCHAR(50),
    subject             VARCHAR(500),
    body                TEXT,
    template_id         VARCHAR(100),
    sent_at             TIMESTAMP WITH TIME ZONE,
    opened_at           TIMESTAMP WITH TIME ZONE,
    replied_at          TIMESTAMP WITH TIME ZONE,
    follow_up_count     INTEGER      NOT NULL DEFAULT 0,
    next_follow_up_at   TIMESTAMP WITH TIME ZONE,
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE INDEX idx_outreach_business_id ON outreach(business_id);
CREATE INDEX idx_outreach_campaign_id ON outreach(campaign_id);
CREATE INDEX idx_outreach_status ON outreach(status);
CREATE INDEX idx_outreach_next_follow_up ON outreach(next_follow_up_at) WHERE status = 'SENT';

-- ============================================================
-- WORKFLOW EXECUTION (Temporal audit log)
-- ============================================================
CREATE TABLE workflow_execution (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    workflow_id     VARCHAR(255) NOT NULL UNIQUE,
    workflow_type   VARCHAR(100) NOT NULL,
    campaign_id     UUID         REFERENCES campaign(id),
    status          VARCHAR(30)  NOT NULL DEFAULT 'STARTED',
    started_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    completed_at    TIMESTAMP WITH TIME ZONE,
    error_message   TEXT,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE INDEX idx_workflow_campaign_id ON workflow_execution(campaign_id);
CREATE INDEX idx_workflow_status ON workflow_execution(status);
