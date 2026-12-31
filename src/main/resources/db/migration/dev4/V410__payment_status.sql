-- Payment status of an application (SRS FR-PAY-05, FR-PAY-07). The system only records the result of the
-- payment; it does not take card or bank payments (SRS out of scope).
-- V402 is already merged as an empty placeholder and must not be edited, so the table is added here.
-- No foreign keys to other modules: application_id is a plain number.
-- No row means NOT_PAID. A row is created when the applicant chooses FULL or INSTALMENT (status PENDING).

CREATE TABLE payment_status (
                                id             BIGSERIAL PRIMARY KEY,
                                application_id BIGINT       NOT NULL,
                                payment_option VARCHAR(20)  NOT NULL,
                                status         VARCHAR(20)  NOT NULL,
                                reference      VARCHAR(100),
                                paid_at        TIMESTAMPTZ,
                                created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
                                updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
                                CONSTRAINT uq_payment_status_application UNIQUE (application_id),
                                CONSTRAINT chk_payment_option CHECK (payment_option IN ('FULL', 'INSTALMENT')),
                                CONSTRAINT chk_payment_status CHECK (status IN ('NOT_PAID', 'PENDING', 'PAID'))
);