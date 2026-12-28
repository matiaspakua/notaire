-- =============================================================================
-- R56__protocol_number_rules.sql
-- =============================================================================
-- Issue #2614 / ADR-041
-- Removes the protocol-number rules added by V56 and keeps every row.
-- =============================================================================

ALTER TABLE folios DROP CONSTRAINT IF EXISTS ex_folios_protocol_deed_number;
DROP INDEX IF EXISTS uq_folios_protocol_number;
DROP TRIGGER IF EXISTS trg_fill_protocol_number_copies ON folios;
DROP FUNCTION IF EXISTS fill_protocol_number_copies();
ALTER TABLE folios DROP CONSTRAINT IF EXISTS fk_folios_deed_number;
ALTER TABLE folios DROP CONSTRAINT IF EXISTS fk_folios_type_protocol;
ALTER TABLE folios DROP CONSTRAINT IF EXISTS ck_folios_deed_number_matches_link;
ALTER TABLE folios DROP COLUMN IF EXISTS deed_number;
ALTER TABLE folios DROP COLUMN IF EXISTS is_auxiliary;
ALTER TABLE deeds DROP CONSTRAINT IF EXISTS uq_deeds_id_number;
ALTER TABLE folio_types DROP CONSTRAINT IF EXISTS uq_folio_types_id_auxiliary;
