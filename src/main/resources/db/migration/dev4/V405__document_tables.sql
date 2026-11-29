-- One row per required document for an application (FR-APP-08, 09).
-- application_id is a foreign key inside DEV04's own tables only.
CREATE TABLE application_document (
                                      id            BIGSERIAL PRIMARY KEY,
                                      application_id BIGINT       NOT NULL REFERENCES application (id),
                                      document_code VARCHAR(100)  NOT NULL,
                                      document_name VARCHAR(255)  NOT NULL,
                                      mandatory     BOOLEAN       NOT NULL,
                                      upload_status VARCHAR(30)   NOT NULL,
                                      file_name     VARCHAR(255),
                                      content_type  VARCHAR(100),
                                      file_size     BIGINT,
                                      storage_path  VARCHAR(500),
                                      uploaded_at   TIMESTAMPTZ,
                                      created_at    TIMESTAMPTZ   NOT NULL,
                                      updated_at    TIMESTAMPTZ   NOT NULL,
                                      CONSTRAINT uq_application_document UNIQUE (application_id, document_code)
);

-- Staff verification history (FR-APP-16, 17). The latest row is the current result.
CREATE TABLE document_verification (
                                       id          BIGSERIAL PRIMARY KEY,
                                       document_id BIGINT        NOT NULL REFERENCES application_document (id),
                                       status      VARCHAR(30)   NOT NULL,
                                       remarks     VARCHAR(1000),
                                       verified_by VARCHAR(100)  NOT NULL,
                                       verified_at TIMESTAMPTZ   NOT NULL
);

CREATE INDEX idx_document_verification_document ON document_verification (document_id);