# Database design rules

One PostgreSQL database `ummm`, schema managed only by Flyway (`ddl-auto: validate`).

## Table ownership
| Folder / module | Tables |
|---|---|
| dev1/identity | user_account, role, permission, role_permission, user_role, otp_record, applicant_account, identity_consent, identity_record, application_draft, form_config, message_template |
| dev1/retention | retention_archive |
| dev2/catalog | (none - IIT data is read live, no permanent copy) |
| dev2/enquiry | enquiry, enquiry_guardian, pending_programme_match |
| dev3/communication | message_log, reminder_rule, chatbot_conversation, chatbot_faq |
| dev3/lead | lead, follow_up |
| dev3/offer | offer_template, conditional_offer |
| dev4/application | application, application_document, document_verification |
| dev4/payment | payment_status |
| dev4/marketing | event, campaign, source_type |
| dev5/routing | counsellor_group, group_member, assignment, assignment_history, enquiry_flag, rejection |
| dev5/audit | audit_log |
| dev5/registration | registration, student_id_map, config_snapshot |

## Rules
1. One owner per table. Only the owning module reads/writes it.
2. No foreign keys between modules. Store `ref_no` / `application_id` as plain columns; resolve through the owner's `api`.
3. Migration files live in `db/migration/devN/`, named `V<N>0<k>__<module>_<what>.sql` (Dev2: V201, V202 ...). Each version number is used once. Never edit a merged file; add a new one.
4. Need a column in someone else's table? Ask the owner to add a migration.
5. `user` is reserved in PostgreSQL: the table is `user_account`.
6. NIC / passport values are stored encrypted (`identity_record`), only after a consent record exists.
7. Dates are UTC `timestamptz`. Primary keys are `bigint generated always as identity`; enquiry reference numbers (ENQ-1042) are a separate unique column.
8. 12-month retention: each module's `RetentionApi` implementation finds, exports, deletes and restores its own data.
