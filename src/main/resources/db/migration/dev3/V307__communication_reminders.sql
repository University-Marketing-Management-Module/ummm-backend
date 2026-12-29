-- Dev3 / communication: reminder waiting periods and per-enquiry tracking (FR-COM-02, 04, 05).
CREATE TABLE reminder_rule (
    code         VARCHAR(20) PRIMARY KEY,
    waiting_days INTEGER NOT NULL CHECK (waiting_days BETWEEN 1 AND 365),
    enabled      BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO reminder_rule (code, waiting_days) VALUES ('NO_ACTION', 3), ('DRAFT', 2), ('UNPAID', 7);

CREATE TABLE reminder_tracking (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ref_no        VARCHAR(40) NOT NULL,
    type          VARCHAR(20) NOT NULL,
    waiting_since TIMESTAMPTZ NOT NULL,
    last_sent_at  TIMESTAMPTZ,
    sent_count    INTEGER NOT NULL DEFAULT 0,
    closed        BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_reminder_tracking UNIQUE (ref_no, type)
);
