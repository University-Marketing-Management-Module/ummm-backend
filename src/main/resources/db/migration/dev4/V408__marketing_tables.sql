-- Marketing tables (FR-EVT-01, 02, 05; campaigns SRS 1.3 and FR-ENQ-06).

-- The agreed enquiry sources. Same values as the shared SourceType enum.
CREATE TABLE source_type (
                             code   VARCHAR(30)  PRIMARY KEY,
                             name   VARCHAR(100) NOT NULL,
                             active BOOLEAN      NOT NULL DEFAULT TRUE
);

INSERT INTO source_type (code, name) VALUES
                                         ('WEB', 'Web portal'),
                                         ('SOCIAL_MEDIA', 'Social media'),
                                         ('EVENT', 'Event'),
                                         ('WALK_IN', 'Walk-in'),
                                         ('TELEPHONE', 'Telephone'),
                                         ('CAMPAIGN', 'Campaign');

-- Marketing events (FR-EVT-02): name, date, location, description, related programmes.
CREATE TABLE event (
                       id              BIGSERIAL PRIMARY KEY,
                       name            VARCHAR(255)  NOT NULL,
                       event_date      DATE          NOT NULL,
                       location        VARCHAR(255),
                       description     VARCHAR(2000),
                       programme_codes VARCHAR(1000),
                       created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
                       updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- Campaigns with a tracking code used in the ?cmp= link.
CREATE TABLE campaign (
                          id          BIGSERIAL PRIMARY KEY,
                          code        VARCHAR(50)   NOT NULL UNIQUE,
                          name        VARCHAR(255)  NOT NULL,
                          description VARCHAR(2000),
                          start_date  DATE,
                          end_date    DATE,
                          active      BOOLEAN       NOT NULL DEFAULT TRUE,
                          created_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
                          updated_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);