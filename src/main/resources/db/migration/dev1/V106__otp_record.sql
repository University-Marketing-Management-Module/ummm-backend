-- Dev1: one row per OTP sent (ENQ-04, FR-ACC-04). The code is stored hashed, never in plain text.
-- target holds a normalised key: lower-case email, or the last 9 digits of a phone number.
CREATE TABLE otp_record (
                            id         BIGSERIAL PRIMARY KEY,
                            channel    VARCHAR(10)  NOT NULL,
                            target     VARCHAR(255) NOT NULL,
                            purpose    VARCHAR(40)  NOT NULL,
                            code_hash  VARCHAR(100) NOT NULL,
                            created_at TIMESTAMPTZ  NOT NULL,
                            expires_at TIMESTAMPTZ  NOT NULL,
                            attempts   INT          NOT NULL DEFAULT 0,
                            status     VARCHAR(12)  NOT NULL DEFAULT 'PENDING'
);

CREATE INDEX idx_otp_record_lookup ON otp_record (channel, target, purpose, created_at);
CREATE INDEX idx_otp_record_created ON otp_record (created_at);