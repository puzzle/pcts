-- Migrate existing data to comply with the new unique index below by archiving duplicate
-- active calculations per member and role. Only the most recent calculation
-- (by publication_date, then id) stays ACTIVE; otherwise, existing duplicates would cause
-- the index creation to fail.

WITH ranked_active_calculations AS (
    SELECT
        id,
        ROW_NUMBER() OVER (
            PARTITION BY member_id, role_id
            ORDER BY publication_date DESC NULLS LAST, id DESC
            ) AS rn
    FROM calculation
    WHERE state = 'ACTIVE'
)
UPDATE calculation
SET state = 'ARCHIVED'
WHERE id IN (
    SELECT id
    FROM ranked_active_calculations
    WHERE rn > 1
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_calculation_active_member_role
    ON calculation (member_id, role_id)
    WHERE state = 'ACTIVE';