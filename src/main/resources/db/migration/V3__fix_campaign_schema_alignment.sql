-- ============================================================
-- V3: Align Campaign table schema with the JPA entity definition
--
-- V1 was written before the entity was finalised. V3 corrects
-- all type/length/nullability mismatches so that:
--   a) Hibernate ddl-auto=validate passes cleanly
--   b) Data stored in the DB never truncates values the entity allows
-- ============================================================

-- ── name ─────────────────────────────────────────────────────────
-- Entity: @Column(name = "name", nullable = false, length = 255)
-- V1    : VARCHAR(100) NOT NULL
ALTER TABLE campaign ALTER COLUMN name TYPE VARCHAR(255);

-- ── description ──────────────────────────────────────────────────
-- Entity: @Column(columnDefinition = "TEXT")
-- V1    : VARCHAR(500)
ALTER TABLE campaign ALTER COLUMN description TYPE TEXT;

-- ── status ───────────────────────────────────────────────────────
-- Entity: @Column(name = "status", nullable = false, length = 50)
-- V1    : VARCHAR(20) NOT NULL
-- Longest status value: CANCELLED = 9 chars (fits in 20), but 50 matches entity
ALTER TABLE campaign ALTER COLUMN status TYPE VARCHAR(50);

-- ── discovery_provider ───────────────────────────────────────────
-- Entity: @Column(name = "discovery_provider", nullable = false, length = 50)
-- V1    : VARCHAR(30) NOT NULL
-- Longest provider value: GOOGLE_PLACES = 13 chars (fits in 30), but 50 matches entity
ALTER TABLE campaign ALTER COLUMN discovery_provider TYPE VARCHAR(50);

-- ── CampaignCriteria: category & location ────────────────────────
-- Entity: @Column(nullable = false) on CampaignCriteria fields
-- V2    : added as nullable (no NOT NULL constraint)
--
-- Safety: set empty-string fallback for any pre-existing rows that have NULL,
-- then enforce the NOT NULL constraint to match the entity annotation.
UPDATE campaign SET category = '' WHERE category IS NULL;
UPDATE campaign SET location = '' WHERE location IS NULL;

ALTER TABLE campaign ALTER COLUMN category SET NOT NULL;
ALTER TABLE campaign ALTER COLUMN location SET NOT NULL;

-- ── Verify indexes still exist (idempotent) ───────────────────────
CREATE INDEX IF NOT EXISTS idx_campaign_category ON campaign (category);
CREATE INDEX IF NOT EXISTS idx_campaign_location  ON campaign (location);
