-- Dev5 / routing tables: course_group, course_group_course, counsellor_group,
-- counsellor_group_course_group, counsellor_group_course, group_member,
-- assignment, assignment_history, enquiry_flag, rejection
-- No foreign keys to other modules' tables. Staff ids, course ids and ref numbers are plain columns.
-- Foreign keys inside this module are allowed.

-- ============================================================
-- T1: COURSE GROUPS (e.g. Computing, Business, Engineering)
-- ============================================================

-- A course group = a named set of courses
CREATE TABLE course_group (
                              id         BIGSERIAL PRIMARY KEY,
                              name       VARCHAR(100) NOT NULL,
                              active     BOOLEAN      NOT NULL DEFAULT TRUE,        -- inactive groups are kept but not used
                              created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
                              updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
-- Group names must be unique, ignoring upper/lower case
CREATE UNIQUE INDEX uq_course_group_name ON course_group (lower(name));

-- Courses inside a course group. A course can be in many groups.
-- The primary key makes it impossible to add the same course twice to one group.
CREATE TABLE course_group_course (
                                     course_group_id BIGINT       NOT NULL REFERENCES course_group(id) ON DELETE CASCADE,
                                     course_id       VARCHAR(50)  NOT NULL,               -- id from the IIT catalogue (plain text, no foreign key)
                                     course_code     VARCHAR(50),                         -- saved copy, so lists still work when IIT is down
                                     course_name     VARCHAR(200),
                                     PRIMARY KEY (course_group_id, course_id)
);
CREATE INDEX idx_course_group_course_course ON course_group_course (course_id);

-- ============================================================
-- T1: COUNSELLOR GROUPS
-- ============================================================

-- A group of counsellors. It handles the courses of its linked course groups,
-- plus optional directly selected courses.
CREATE TABLE counsellor_group (
                                  id         BIGSERIAL PRIMARY KEY,
                                  name       VARCHAR(100) NOT NULL,
                                  active     BOOLEAN      NOT NULL DEFAULT TRUE,        -- inactive groups get no new enquiries
                                  created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
                                  updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX uq_counsellor_group_name ON counsellor_group (lower(name));

-- Which course groups a counsellor group handles
CREATE TABLE counsellor_group_course_group (
                                               counsellor_group_id BIGINT NOT NULL REFERENCES counsellor_group(id) ON DELETE CASCADE,
                                               course_group_id     BIGINT NOT NULL REFERENCES course_group(id),
                                               PRIMARY KEY (counsellor_group_id, course_group_id)
);

-- Optional: courses picked directly on a counsellor group
CREATE TABLE counsellor_group_course (
                                         counsellor_group_id BIGINT       NOT NULL REFERENCES counsellor_group(id) ON DELETE CASCADE,
                                         course_id           VARCHAR(50)  NOT NULL,
                                         course_code         VARCHAR(50),
                                         course_name         VARCHAR(200),
                                         PRIMARY KEY (counsellor_group_id, course_id)
);

-- A staff member (counsellor or marketing officer) inside a counsellor group.
-- The same staff member can be in many groups.
CREATE TABLE group_member (
                              id                    BIGSERIAL PRIMARY KEY,
                              group_id              BIGINT       NOT NULL REFERENCES counsellor_group(id),
                              staff_id              BIGINT       NOT NULL,             -- Dev1 staff user id (plain column, no foreign key)
                              display_name          VARCHAR(150),                      -- shown on screens
                              member_role           VARCHAR(30)  NOT NULL,             -- COUNSELLOR or MARKETING_OFFICER
                              active                BOOLEAN      NOT NULL DEFAULT TRUE,
                              current_enquiry_count INT          NOT NULL DEFAULT 0,   -- workload counter used by T2 / T4
                              created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
                              CONSTRAINT uq_group_member UNIQUE (group_id, staff_id)   -- same person only once per group
);
CREATE INDEX idx_group_member_staff ON group_member (staff_id);

-- ============================================================
-- T2 / T3: who an enquiry is assigned to right now (one row per enquiry)
-- ============================================================
CREATE TABLE assignment (
                            id              BIGSERIAL PRIMARY KEY,
                            ref_no          VARCHAR(50)  NOT NULL UNIQUE,            -- enquiry reference number
                            counsellor_id   BIGINT       NOT NULL,                   -- staff id of the counsellor
                            group_id        BIGINT       REFERENCES counsellor_group(id),
                            assignment_type VARCHAR(20)  NOT NULL,                   -- AUTOMATIC or MANUAL
                            assigned_by     VARCHAR(100) NOT NULL,                   -- staff username or "system"
                            created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
                            updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_assignment_counsellor ON assignment (counsellor_id);

-- ============================================================
-- T5: every assignment change, kept forever
-- ============================================================
CREATE TABLE assignment_history (
                                    id                BIGSERIAL PRIMARY KEY,
                                    ref_no            VARCHAR(50)  NOT NULL,
                                    old_counsellor_id BIGINT,                                -- empty for the first assignment
                                    new_counsellor_id BIGINT       NOT NULL,
                                    change_type       VARCHAR(20)  NOT NULL,                 -- AUTOMATIC or MANUAL
                                    changed_by        VARCHAR(100) NOT NULL,
                                    reason            TEXT,
                                    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_assignment_history_ref ON assignment_history (ref_no);

-- ============================================================
-- T7: shared-contact flags raised when two enquiries use the same contact details
-- ============================================================
CREATE TABLE enquiry_flag (
                              id           BIGSERIAL PRIMARY KEY,
                              ref_no       VARCHAR(50)  NOT NULL,
                              other_ref_no VARCHAR(50)  NOT NULL,
                              reason       TEXT,
                              status       VARCHAR(20)  NOT NULL DEFAULT 'OPEN',      -- OPEN, KEPT_SEPARATE or LINKED
                              reviewed_by  VARCHAR(100),
                              reviewed_at  TIMESTAMPTZ,
                              created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_enquiry_flag_status ON enquiry_flag (status);

-- ============================================================
-- T8: rejections. The reason is mandatory. There is no cancel table or endpoint.
-- ============================================================
CREATE TABLE rejection (
                           id          BIGSERIAL PRIMARY KEY,
                           ref_no      VARCHAR(50)  NOT NULL,
                           entity_type VARCHAR(20)  NOT NULL,                      -- ENQUIRY or APPLICATION
                           reason      TEXT         NOT NULL,
                           rejected_by VARCHAR(100) NOT NULL,
                           created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_rejection_ref ON rejection (ref_no);