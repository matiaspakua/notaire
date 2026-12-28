-- Read-only check of protocol numbers before V56 (issue #2614, ADR-041).
-- Lists the same rows the migration would refuse. Changes nothing.
BEGIN READ ONLY;

SELECT line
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
       ) listed
 ORDER BY line;

ROLLBACK;
