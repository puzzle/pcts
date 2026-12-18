ALTER TABLE calculation
   ADD COLUMN date_of_archival DATE;

UPDATE calculation
SET date_of_archival = CURRENT_DATE
WHERE state = 'ARCHIVED'
  AND date_of_archival IS NULL;