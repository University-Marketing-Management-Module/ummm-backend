-- Event participants and marketing performance inputs (Sprint 1: Jira "campaign, event and source data").
-- V408 is already merged and must not be edited, so these tables are added here.
-- No foreign keys to other modules: ref_no is the enquiry reference kept as plain text.

-- People who registered for, or attended, a marketing event.
CREATE TABLE event_participant (
                                   id            BIGSERIAL PRIMARY KEY,
                                   event_id      BIGINT       NOT NULL REFERENCES event (id),
                                   ref_no        VARCHAR(50)  NOT NULL,
                                   attended      BOOLEAN      NOT NULL DEFAULT FALSE,
                                   registered_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
                                   CONSTRAINT uq_event_participant UNIQUE (event_id, ref_no)
);

CREATE INDEX idx_event_participant_ref_no ON event_participant (ref_no);

-- Money entered by staff for a campaign or an event: what was spent and what was earned.
-- Leads and applications are not stored here; they are counted from enquiries and applications.
-- Several rows per campaign or event are allowed (for example one per month); the dashboard adds them up.
CREATE TABLE performance_metric (
                                    id          BIGSERIAL PRIMARY KEY,
                                    campaign_id BIGINT         REFERENCES campaign (id),
                                    event_id    BIGINT         REFERENCES event (id),
                                    recorded_on DATE           NOT NULL,
                                    spend       NUMERIC(12, 2) NOT NULL DEFAULT 0,
                                    revenue     NUMERIC(12, 2) NOT NULL DEFAULT 0,
                                    note        VARCHAR(500),
                                    created_at  TIMESTAMPTZ    NOT NULL DEFAULT now(),
    -- A row belongs to exactly one of: a campaign, an event.
                                    CONSTRAINT chk_metric_target CHECK ((campaign_id IS NOT NULL) <> (event_id IS NOT NULL)),
                                    CONSTRAINT chk_metric_amounts CHECK (spend >= 0 AND revenue >= 0)
);

CREATE INDEX idx_performance_metric_campaign ON performance_metric (campaign_id);
CREATE INDEX idx_performance_metric_event ON performance_metric (event_id);