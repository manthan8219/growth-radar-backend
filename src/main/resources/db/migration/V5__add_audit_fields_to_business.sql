-- Audit fields added when the audit feature was introduced.
-- website_status tracks the result of the HTTP probe.
-- website_title and audited_at support display and filtering.

ALTER TABLE business
    ADD COLUMN website_status  VARCHAR(20),
    ADD COLUMN website_title   VARCHAR(500),
    ADD COLUMN audited_at      TIMESTAMPTZ;
