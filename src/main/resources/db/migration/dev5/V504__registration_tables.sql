-- One registration per paid application
CREATE TABLE registration (
                              id                     bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                              application_id         bigint       NOT NULL UNIQUE,
                              ref_no                 varchar(50)  NOT NULL,
                              physical_docs_verified boolean      NOT NULL,
                              iit_id                 varchar(50)  UNIQUE,
                              partner_id             varchar(50),
                              created_at             timestamptz  NOT NULL
);