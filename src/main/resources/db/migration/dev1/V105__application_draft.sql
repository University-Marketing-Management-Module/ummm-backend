-- Dev1: application drafts saved by reference number (FR-APP-06). The reference number is a plain column, no foreign keys to other modules.
CREATE TABLE application_draft (
                                   id         BIGSERIAL PRIMARY KEY,
                                   ref_no     VARCHAR(40)  NOT NULL UNIQUE,
                                   draft_json TEXT         NOT NULL,
                                   submitted  BOOLEAN      NOT NULL DEFAULT FALSE,
                                   updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_application_draft_unsubmitted ON application_draft (submitted, updated_at);