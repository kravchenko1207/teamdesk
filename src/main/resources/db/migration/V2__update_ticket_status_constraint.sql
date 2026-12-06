ALTER TABLE tickets
DROP CONSTRAINT tickets_status_check,

   ADD CONSTRAINT tickets_status_check
        CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED'));