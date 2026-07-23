-- ============================================================
-- V2: Refactor Campaign Criteria
--
-- Replaces the keyword/location element-collection tables with
-- embedded columns on the campaign table (CampaignCriteria VO).
--
-- Before: campaign_keywords (many-to-many), campaign_locations (many-to-many)
-- After : category + location + radius_km embedded directly in campaign row
--
-- max_businesses column (already present) is reused for CampaignCriteria.maxResults.
-- ============================================================

-- 1. Add CampaignCriteria embedded columns to campaign table
ALTER TABLE campaign
    ADD COLUMN IF NOT EXISTS category  VARCHAR(100),
    ADD COLUMN IF NOT EXISTS location  VARCHAR(255),
    ADD COLUMN IF NOT EXISTS radius_km INTEGER;

-- 2. Remove element-collection tables (superseded by embedded columns)
DROP TABLE IF EXISTS campaign_keywords;
DROP TABLE IF EXISTS campaign_locations;

-- 3. Update CampaignStatus enum values: add CANCELLED, rename STOPPED → CANCELLED
--    (safe because no rows exist yet in dev; in production this would need a data migration)
UPDATE campaign SET status = 'CANCELLED' WHERE status = 'STOPPED';

-- 4. Add index on category for future discovery-module queries
CREATE INDEX IF NOT EXISTS idx_campaign_category ON campaign (category);
CREATE INDEX IF NOT EXISTS idx_campaign_location  ON campaign (location);
