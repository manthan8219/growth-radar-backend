ALTER TABLE business
  ADD COLUMN https_enabled      BOOLEAN,
  ADD COLUMN has_meta_desc      BOOLEAN,
  ADD COLUMN has_h1             BOOLEAN,
  ADD COLUMN has_phone_on_site  BOOLEAN,
  ADD COLUMN has_contact_form   BOOLEAN,
  ADD COLUMN has_analytics      BOOLEAN,
  ADD COLUMN social_links       VARCHAR(500),
  ADD COLUMN cms_platform       VARCHAR(100),
  ADD COLUMN audit_summary      TEXT,
  ADD COLUMN audit_issues       TEXT;
