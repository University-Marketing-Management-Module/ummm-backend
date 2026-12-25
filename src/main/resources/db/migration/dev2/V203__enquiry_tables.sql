CREATE SEQUENCE enquiry_ref_seq START 1044;

CREATE TABLE enquiry (
    id                       bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ref_no                   varchar(20)  NOT NULL UNIQUE,
    status                   varchar(40)  NOT NULL DEFAULT 'NEW',
    entry_path               varchar(20)  NOT NULL,
    title                    varchar(10)  NOT NULL,
    first_name               varchar(100) NOT NULL,
    middle_name              varchar(100),
    last_name                varchar(100) NOT NULL,
    age_group                varchar(20)  NOT NULL,
    email                    varchar(254) NOT NULL,
    phone                    varchar(30)  NOT NULL,
    preferred_contact_method varchar(10)  NOT NULL,
    source                   varchar(30)  NOT NULL,
    programme_id             varchar(100),
    programme                varchar(255),
    intake                   varchar(100),
    intake_year              integer,
    help_message             varchar(2000),
    campaign_id              varchar(100),
    event_id                 bigint,
    duplicate_of_ref_no      varchar(20),
    contact_consent          boolean      NOT NULL,
    marketing_consent        boolean      NOT NULL DEFAULT false,
    created_at               timestamptz  NOT NULL DEFAULT now(),
    updated_at               timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX idx_enquiry_email_phone ON enquiry (email, phone);

CREATE TABLE enquiry_guardian (
    id                  bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    enquiry_id          bigint       NOT NULL UNIQUE REFERENCES enquiry (id) ON DELETE CASCADE,
    guardian_name       varchar(200) NOT NULL,
    relationship        varchar(30)  NOT NULL,
    guardian_phone      varchar(30)  NOT NULL,
    guardian_email      varchar(254),
    guardian_consent    boolean      NOT NULL,
    submitted_by_parent boolean      NOT NULL DEFAULT false
);

CREATE TABLE pending_programme_match (
    id                   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    enquiry_id           bigint NOT NULL UNIQUE REFERENCES enquiry (id) ON DELETE CASCADE,
    entered_programme    varchar(255),
    matched_programme_id varchar(100),
    matched_at           timestamptz,
    created_at           timestamptz NOT NULL DEFAULT now()
);
