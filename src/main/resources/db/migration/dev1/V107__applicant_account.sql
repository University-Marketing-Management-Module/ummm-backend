-- Dev1: links an enquiry reference number to an applicant's login account (FR-ACC-01, 02, 03).
-- ref_no is a plain column (no foreign key to other modules). One account can hold several references (a second application).
CREATE TABLE applicant_account (
                                   id              BIGSERIAL PRIMARY KEY,
                                   ref_no          VARCHAR(40) NOT NULL UNIQUE,
                                   user_account_id BIGINT      NOT NULL REFERENCES user_account (id),
                                   created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_applicant_account_user ON applicant_account (user_account_id);