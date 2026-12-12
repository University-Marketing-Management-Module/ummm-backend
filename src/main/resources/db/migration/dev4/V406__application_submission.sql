-- Submission data (FR-APP-11, 13, 14).
ALTER TABLE application
    ADD COLUMN submitted_at             TIMESTAMPTZ,
    ADD COLUMN privacy_notice_accepted  BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN guardian_consent         BOOLEAN NOT NULL DEFAULT FALSE;