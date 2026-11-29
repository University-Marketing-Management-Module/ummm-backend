-- Dev1 identity tables (Sprint 1): accounts, roles, permissions.
-- Foreign keys are allowed only inside this module's own tables.
CREATE TABLE user_account (
                              id            BIGSERIAL PRIMARY KEY,
                              email         VARCHAR(255) NOT NULL UNIQUE,
                              password_hash VARCHAR(100) NOT NULL,
                              full_name     VARCHAR(150) NOT NULL,
                              user_type     VARCHAR(20)  NOT NULL CHECK (user_type IN ('STAFF','APPLICANT')),
                              enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
                              created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE role (
                      id      BIGSERIAL PRIMARY KEY,
                      code    VARCHAR(50)  NOT NULL UNIQUE,
                      name    VARCHAR(100) NOT NULL,
                      enabled BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE permission (
                            id          BIGSERIAL PRIMARY KEY,
                            code        VARCHAR(60)  NOT NULL UNIQUE,
                            description VARCHAR(200)
);

CREATE TABLE role_permission (
                                 role_id       BIGINT NOT NULL REFERENCES role(id),
                                 permission_id BIGINT NOT NULL REFERENCES permission(id),
                                 PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE user_role (
                           user_id BIGINT NOT NULL REFERENCES user_account(id),
                           role_id BIGINT NOT NULL REFERENCES role(id),
                           PRIMARY KEY (user_id, role_id)
);