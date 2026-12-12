-- Locks the personal and course details once an offer is issued (FR-APP-12).
ALTER TABLE application
    ADD COLUMN details_locked BOOLEAN NOT NULL DEFAULT FALSE;