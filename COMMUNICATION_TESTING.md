
# Dev3 Communication Module - Testing Guide

## 1. Overview

This document explains how to verify notification delivery and message logging in the Dev3 communication module.

Currently, email and SMS delivery use console simulations. No real emails or SMS messages are sent.

## 2. Run the Backend Tests

Open a terminal in the backend project directory and execute:

```bash
mvn test
```

A successful build confirms that the automated tests passed.

## 3. Verify Email Notifications in the Console

When an email notification is sent, the EmailAdapter prints the following information:

- Recipient email address
- Email subject
- Message content
- Delivery status

Example console output:

```text
========== EMAIL ==========
To      : applicant@example.com
Subject : ENQUIRY_CONFIRMATION
Message : Template: ENQUIRY_CONFIRMATION, Parameters: {}
Status  : Console simulation
===========================
```

The output confirms that the email adapter was called. It does not mean that a real email was delivered.

## 4. Verify SMS Notifications

SMS notifications are handled by SmsAdapter using a console simulation.

Check the backend terminal for the SMS output.

## 5. Verify Message Log Persistence

Notifications are recorded in the PostgreSQL `message_log` table.

Connect to the database:

```bash
psql -U ummm -d ummm
```

View recent notification records:

```sql
SELECT
    message_id,
    recipient,
    channel,
    template_code,
    status,
    error_message,
    created_at,
    sent_at
FROM message_log
ORDER BY created_at DESC
LIMIT 10;
```

Expected statuses:

- SENT: Notification adapter completed successfully.
- FAILED: Notification delivery failed.

Exit PostgreSQL:

```sql
\q
```

## 6. Automated Test Coverage

The communication module includes:

- NotificationSenderTest: tests EMAIL, SMS, unsupported channels and failed delivery.
- NotificationLoggingIntegrationTest: verifies message log persistence using PostgreSQL.
- FakeNotificationSender: records notifications in memory for tests without sending real messages.

## 7. Important Notes

- Email and SMS adapters currently simulate delivery through console output.
- Real email and SMS provider integration is not yet configured.
- Failed delivery is tested using a mocked adapter.
- The fake notification sender is intended for automated tests.
