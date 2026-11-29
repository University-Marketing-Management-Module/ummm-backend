-- Personal and course details collected in application phase 1 (FR-APP-05).
-- Nullable because a draft is created before the applicant fills these in.
ALTER TABLE application
    ADD COLUMN address      VARCHAR(500),
    ADD COLUMN country      VARCHAR(100),
    ADD COLUMN branch       VARCHAR(100),
    ADD COLUMN programme    VARCHAR(100),
    ADD COLUMN intake       VARCHAR(100),
    ADD COLUMN study_mode   VARCHAR(50);