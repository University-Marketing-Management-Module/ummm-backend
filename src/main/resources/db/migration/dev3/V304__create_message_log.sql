-- Dev3 / communication: message logging table
-- Stores notification delivery details.

CREATE TABLE message_log (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    message_id      VARCHAR(100) NOT NULL UNIQUE,
    recipient       VARCHAR(255) NOT NULL,
    channel         VARCHAR(20) NOT NULL,
    template_code   VARCHAR(100) NOT NULL,
    status          VARCHAR(30) NOT NULL,
    error_message   TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sent_at         TIMESTAMPTZ
);