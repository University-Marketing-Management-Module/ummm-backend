-- Dev5 / audit tables: audit_log
-- Stores one row for every important action in the system (SRS 1.3, FR-ENQ-10).
-- Rows are only added, never edited or deleted.
CREATE TABLE audit_log (
                           id          BIGSERIAL PRIMARY KEY,            -- auto-increment row id
                           actor       VARCHAR(100) NOT NULL,            -- who did it (staff username)
                           action      VARCHAR(100) NOT NULL,            -- what happened, e.g. ENQUIRY_REJECTED
                           entity_type VARCHAR(50),                      -- what it happened to, e.g. ENQUIRY
                           ref_no      VARCHAR(50),                      -- reference number, e.g. ENQ-1042 (plain text, no foreign key)
                           details     TEXT,                             -- free text, e.g. the rejection reason
                           created_at  TIMESTAMPTZ NOT NULL DEFAULT now()-- when it happened (with time zone)
);

-- Indexes make the search filters fast
CREATE INDEX idx_audit_ref     ON audit_log(ref_no);
CREATE INDEX idx_audit_actor   ON audit_log(actor);
CREATE INDEX idx_audit_created ON audit_log(created_at);