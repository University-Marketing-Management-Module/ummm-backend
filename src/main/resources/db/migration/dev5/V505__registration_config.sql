-- Admin overrides, one row per course
CREATE TABLE config_snapshot (
                                 id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                 course_id   varchar(50)  NOT NULL UNIQUE,
                                 course_name varchar(255),
                                 overrides   text         NOT NULL,   -- JSON
                                 updated_by  varchar(255) NOT NULL,
                                 updated_at  timestamptz  NOT NULL
);