-- Dev4 / application table. No foreign keys to other modules' tables.
CREATE TABLE application (
                             id              BIGSERIAL PRIMARY KEY,
                             ref_no          VARCHAR(255) NOT NULL UNIQUE,
                             status          VARCHAR(255) NOT NULL,
                             document_status VARCHAR(255) NOT NULL,
                             created_at      TIMESTAMPTZ  NOT NULL,
                             updated_at      TIMESTAMPTZ  NOT NULL
);