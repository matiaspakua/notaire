-- =============================================================================
-- V56__protocol_number_rules.sql
-- =============================================================================
-- Issue #2614 / CU28 / CU81 / CU86 / CU87 / ADR-041
-- Deed numbers, folio numbers and a folio's deed stay unique in one notary,
-- year and protocol. Existing duplicates abort the migration and are listed.
-- =============================================================================

LOCK TABLE deeds, folios, folio_types IN SHARE ROW EXCLUSIVE MODE;

DO $$
DECLARE
    listing text;
BEGIN
    SELECT string_agg(line, E'\n' ORDER BY line)
      INTO listing
      FROM (
        SELECT format(
                   'folio %s number %s notary %s year %s %s',
                   f.id,
                   f.number,
                   f.fk_id_notary_person,
                   f.year_number,
                   CASE WHEN t.is_auxiliary THEN 'auxiliary' ELSE 'principal' END
               ) AS line
          FROM folios f
          JOIN folio_types t ON t.id = f.fk_id_folio_type
          JOIN (
                SELECT f2.fk_id_notary_person AS notary_id,
                       f2.year_number AS year_number,
                       t2.is_auxiliary AS is_auxiliary,
                       f2.number AS number
                  FROM folios f2
                  JOIN folio_types t2 ON t2.id = f2.fk_id_folio_type
                 GROUP BY 1, 2, 3, 4
                HAVING COUNT(*) > 1
               ) dup
            ON dup.notary_id = f.fk_id_notary_person
           AND dup.year_number = f.year_number
           AND dup.is_auxiliary = t.is_auxiliary
           AND dup.number = f.number
        UNION ALL
        SELECT format(
                   'deed %s folio %s notary %s year %s %s',
                   d.number,
                   f.id,
                   f.fk_id_notary_person,
                   f.year_number,
                   CASE WHEN t.is_auxiliary THEN 'auxiliary' ELSE 'principal' END
               ) AS line
          FROM folios f
          JOIN deeds d ON d.id = f.fk_id_deed
          JOIN folio_types t ON t.id = f.fk_id_folio_type
          JOIN (
                SELECT f2.fk_id_notary_person AS notary_id,
                       f2.year_number AS year_number,
                       t2.is_auxiliary AS is_auxiliary,
                       d2.number AS number
                  FROM folios f2
                  JOIN deeds d2 ON d2.id = f2.fk_id_deed
                  JOIN folio_types t2 ON t2.id = f2.fk_id_folio_type
                 GROUP BY 1, 2, 3, 4
                HAVING COUNT(DISTINCT d2.id) > 1
               ) dup
            ON dup.notary_id = f.fk_id_notary_person
           AND dup.year_number = f.year_number
           AND dup.is_auxiliary = t.is_auxiliary
           AND dup.number = d.number
      ) listed;

    IF listing IS NOT NULL THEN
        RAISE EXCEPTION 'V56 aborted:%', E'\n' || listing;
    END IF;
END $$;

CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE deeds
    ADD CONSTRAINT uq_deeds_id_number UNIQUE (id, number);

ALTER TABLE folio_types
    ADD CONSTRAINT uq_folio_types_id_auxiliary UNIQUE (id, is_auxiliary);

ALTER TABLE folios
    ADD COLUMN deed_number INTEGER,
    ADD COLUMN is_auxiliary BOOLEAN;

UPDATE folios f
   SET deed_number = d.number
  FROM deeds d
 WHERE d.id = f.fk_id_deed;

UPDATE folios f
   SET is_auxiliary = t.is_auxiliary
  FROM folio_types t
 WHERE t.id = f.fk_id_folio_type;

ALTER TABLE folios
    ALTER COLUMN is_auxiliary SET NOT NULL;

ALTER TABLE folios
    ADD CONSTRAINT ck_folios_deed_number_matches_link
    CHECK (
        (fk_id_deed IS NULL AND deed_number IS NULL)
        OR (fk_id_deed IS NOT NULL AND deed_number IS NOT NULL)
    );

ALTER TABLE folios
    ADD CONSTRAINT fk_folios_deed_number
    FOREIGN KEY (fk_id_deed, deed_number)
    REFERENCES deeds (id, number)
    ON UPDATE CASCADE;

ALTER TABLE folios
    ADD CONSTRAINT fk_folios_type_protocol
    FOREIGN KEY (fk_id_folio_type, is_auxiliary)
    REFERENCES folio_types (id, is_auxiliary)
    ON UPDATE CASCADE;

CREATE OR REPLACE FUNCTION fill_protocol_number_copies()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = public
AS $$
BEGIN
    IF NEW.fk_id_deed IS NULL THEN
        NEW.deed_number := NULL;
    ELSE
        SELECT d.number INTO NEW.deed_number
          FROM deeds d
         WHERE d.id = NEW.fk_id_deed;
    END IF;

    SELECT t.is_auxiliary INTO NEW.is_auxiliary
      FROM folio_types t
     WHERE t.id = NEW.fk_id_folio_type;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_fill_protocol_number_copies
    BEFORE INSERT OR UPDATE ON folios
    FOR EACH ROW EXECUTE FUNCTION fill_protocol_number_copies();

CREATE UNIQUE INDEX uq_folios_protocol_number
    ON folios (fk_id_notary_person, year_number, is_auxiliary, number);

ALTER TABLE folios
    ADD CONSTRAINT ex_folios_protocol_deed_number
    EXCLUDE USING gist (
        fk_id_notary_person WITH =,
        year_number WITH =,
        is_auxiliary WITH =,
        deed_number WITH =,
        fk_id_deed WITH <>
    )
    WHERE (deed_number IS NOT NULL);
