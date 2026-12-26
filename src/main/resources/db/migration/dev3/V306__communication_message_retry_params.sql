-- Dev3 / communication: store counsellor email content and reference for retries.

ALTER TABLE message_log
ADD COLUMN subject VARCHAR(255),
ADD COLUMN message_body TEXT,
ADD COLUMN reference_number VARCHAR(100);
