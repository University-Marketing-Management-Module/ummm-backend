
-- Dev3: Chatbot conversation and FAQ tables
-- Covers COM-08, COM-09 and supports COM-10 engagement reports.
-- No foreign keys to other modules.

CREATE TABLE chatbot_conversation (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    session_id VARCHAR(100) NOT NULL UNIQUE,
    messages JSONB NOT NULL DEFAULT '[]'::jsonb,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    handover_requested BOOLEAN NOT NULL DEFAULT FALSE,
    handover_reason TEXT,
    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_message_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMPTZ,

    CONSTRAINT chk_chatbot_conversation_status
        CHECK (status IN ('ACTIVE', 'COMPLETED', 'HANDED_OVER')),

    CONSTRAINT chk_chatbot_handover_reason
        CHECK (
            handover_requested = FALSE
            OR (
                handover_reason IS NOT NULL
                AND LENGTH(TRIM(handover_reason)) > 0
            )
        )
);

CREATE INDEX idx_chatbot_conversation_status
    ON chatbot_conversation(status);

CREATE INDEX idx_chatbot_conversation_started_at
    ON chatbot_conversation(started_at);


CREATE TABLE chatbot_faq (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    question TEXT NOT NULL,
    answer TEXT NOT NULL,
    category VARCHAR(100),
    keywords TEXT[] NOT NULL DEFAULT '{}',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_chatbot_faq_active
    ON chatbot_faq(is_active);
