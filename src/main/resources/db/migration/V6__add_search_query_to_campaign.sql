-- V6: Add optional search_query to campaign criteria
-- Allows users to refine discovery with a specific keyword beyond the category.
-- e.g. category="IT Services", search_query="React developers"

ALTER TABLE campaign ADD COLUMN search_query VARCHAR(255);
