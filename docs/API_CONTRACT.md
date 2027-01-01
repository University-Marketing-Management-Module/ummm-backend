# UMMM API Contract (main, shared by all)

Single source of truth. Change only by pull request approved by the owner of the section AND all callers. Swagger UI: `http://localhost:8080/swagger-ui.html` (one group per developer).

## Conventions
- Base path `/api/v1`, JSON, JWT secured unless `public` / `internal` / `signed`.
- Error shape (always): `{status, code, message, fields:{}}`.
- Lists: query `page,size,sort` -> `{content,page,size,totalElements}`.
- JWT claims: account id, type (`STAFF`|`APPLICANT`), roles, permissions.
- Public enquiry/application steps send `otpToken` (body or header `X-Otp-Token`).
- `internal` = called through the Java `api` interface; never open to the public.
- No cancel endpoint for enquiries/applications. No endpoint to change registered email/phone.
- Every state change calls `AuditApi.log`.
- Paths: kebab-case, plural nouns; `{refNo}` = enquiry reference (ENQ-1042), `{id}` = numeric id.

## Permission codes
`ENQUIRY_VIEW`, `ENQUIRY_CREATE_STAFF`, `ENQUIRY_EXPORT`, `ENQUIRY_REJECT`, `OFFER_ISSUE`, `OFFER_TEMPLATE_MANAGE`, `AUDIT_VIEW`, `ROLE_MANAGE`, `STAFF_MANAGE`, `FORM_CONFIG`, `TEMPLATE_MANAGE`, `RETENTION_MANAGE`, `LEAD_MANAGE`, `MESSAGE_SEND`, `CHAT_REVIEW`, `REPORT_VIEW`, `APPLICATION_REVIEW`, `DOCUMENT_VERIFY`, `EVENT_MANAGE`, `CAMPAIGN_MANAGE`, `GROUP_MANAGE`, `ASSIGN_OVERRIDE`, `WORKLOAD_VIEW`, `FLAG_REVIEW`, `COURSE_CONFIG_VIEW`, `COURSE_CONFIG_EDIT`, `REGISTRATION_MANAGE`

## Java service interfaces (the ONLY way modules call each other)
| Interface | Package | Owner | Methods | Returns |
|---|---|---|---|---|
| AuditApi | `com.ummm.dev5.audit.api` | Dev5 | log(actor, action, entityType, refNo, details) | void |
| OtpApi | `com.ummm.dev1.identity.api` | Dev1 | send(channel, target, purpose); verify(channel, target, purpose, code) | verify -> otpToken |
| RecipientApi | `com.ummm.dev1.identity.api` | Dev1 | resolve(refNo, messageType) | to, channel, allowed, reason |
| DraftApi | `com.ummm.dev1.identity.api` | Dev1 | get(refNo); save(refNo, json); markSubmitted(refNo); listUnsubmitted(olderThan) | draft JSON / refNos |
| ApplicantAccountApi | `com.ummm.dev1.identity.api` | Dev1 | createFromApplication(refNo) | account id |
| TemplateApi | `com.ummm.dev1.identity.api` | Dev1 | get(templateCode, sourceInstitution) | template text |
| NotificationApi | `com.ummm.dev3.communication.api` | Dev3 | send(to, channel, templateCode, params) | message id |
| OfferApi | `com.ummm.dev3.offer.api` | Dev3 | getByApplication(applicationId) | offer details |
| CourseApi | `com.ummm.dev2.catalog.api` | Dev2 | getCourse(id); documents(id); fees(id); paymentStructures(id); intakes(id) | course DTOs (live from IIT) |
| EnquiryApi | `com.ummm.dev2.enquiry.api` | Dev2 | get(refNo); contact(refNo); search(filter,page); createByStaff(request); updateStatus(refNo,status); statistics(groupBy) | enquiry DTOs, counts |
| ApplicationApi | `com.ummm.dev4.application.api` | Dev4 | get(applicationId); byRefNo(refNo); updateStatus(applicationId,status); reviewQueue(page) | application DTOs |
| PaymentApi | `com.ummm.dev4.payment.api` | Dev4 | status(applicationId) | NOT_PAID | PENDING | PAID |
| SourceApi | `com.ummm.dev4.marketing.api` | Dev4 | sources(); events(); campaigns(); campaign(code) | source, event, campaign DTOs |
| AssignmentApi | `com.ummm.dev5.routing.api` | Dev5 | autoAssign(refNo, programmeCode); getAssignee(refNo) | counsellor id |
| FlagApi | `com.ummm.dev5.routing.api` | Dev5 | raise(refNo, otherRefNo, reason) | flag id |
| RegistrationApi | `com.ummm.dev5.registration.api` | Dev5 | start(applicationId) | registration id |
| RetentionApi | `com.ummm.shared.api` | 2,3,4 implement; Dev1 calls | findInactive(cutoff); export(id); delete(id); restore(payload) | archive payload |

## Events (`com.ummm.shared.events.Events`)
| Event | Published by |
|---|---|
| EnquiryCreated | Dev2 |
| EnquiryAssigned / Reassigned | Dev5 |
| ApplicationSubmitted | Dev4 |
| DocumentRejected | Dev4 |
| OfferIssued | Dev3 |
| PaymentPaid | Dev4 |
| StudentRegistered | Dev5 |
| IitApiFailed | Dev2 |

## Dev1 - Security, accounts, drafts, recipient rules
| Method | Path | Access | Request / response |
|---|---|---|---|
| POST | `/auth/login` | public | body {email,password} -> {accessToken,refreshToken,userType,roles} |
| POST | `/auth/refresh` | public | body {refreshToken} -> {accessToken} |
| POST | `/auth/forgot-password, /auth/reset-password` | public + OTP | password reset (otpToken) |
| POST | `/otp/send` | public, rate limited | {channel,target,purpose} -> 204 |
| POST | `/otp/verify` | public | {channel,target,purpose,code} -> {otpToken} |
| POST | `/me/change-password` | signed in + OTP | {oldPassword,newPassword,otpToken}. No endpoint for email/phone change |
| GET, POST | `/me/identity-consent` | applicant | show privacy notice / record consent |
| POST | `/me/identity` | applicant | {type NIC|PASSPORT,number}; 403 without consent |
| GET, PUT | `/drafts/{refNo}` | otpToken or applicant | draft JSON |
| GET, POST, PUT | `/admin/roles` | ROLE_MANAGE | create/edit roles |
| PATCH | `/admin/roles/{id}/enabled` | ROLE_MANAGE | {enabled} |
| GET | `/admin/permissions` | ROLE_MANAGE | permission codes |
| GET, POST, PUT | `/admin/staff` | STAFF_MANAGE | staff accounts |
| POST | `/admin/accounts/applicant` | STAFF_MANAGE | admin-created applicant account |
| GET, PUT | `/admin/forms, /admin/message-templates` | FORM_CONFIG, TEMPLATE_MANAGE | per source institution |
| POST | `/recipients/resolve` | internal | {refNo,messageType} -> {to,channel,allowed,reason} |
| GET, POST | `/admin/retention/archive, /admin/retention/restore/{id}` | RETENTION_MANAGE | view / restore archive |

## Guest access to the application flow

These endpoints need no login. The application module checks the otpToken or link token itself, and rejects a request with neither.
Token locations: request body (start, submit) or the `X-Otp-Token` / `X-Link-Token` headers (read, edit, documents).
Staff with a JWT also work.

| Method | Path |
|---|---|
| POST | `/api/v1/applications`, `/api/v1/applications/{id}/submit`, `/api/v1/applications/{id}/documents` |
| GET | `/api/v1/applications/{id}`, `/api/v1/applications/{id}/documents`, `/api/v1/documents/{id}/file` |
| PUT | `/api/v1/applications/{id}`, `/api/v1/documents/{id}` |
| GET, PUT | `/api/v1/drafts/{refNo}` | guest with `X-Link-Token` (APPLICATION_LINK for that reference) or `X-Otp-Token` (START_APPLICATION for that enquiry's email or phone); staff with APPLICATION_REVIEW may read |
| GET | `/api/v1/applications/{id}/payment` | guest with `X-Link-Token` or `X-Otp-Token` of that application; staff with APPLICATION_REVIEW |
| POST | `/api/v1/applications/{id}/payment/option` | guest with `X-Link-Token` or `X-Otp-Token` of that application |

`POST /api/v1/payments/webhook` is public because the payment provider calls it. The payment module checks the `X-Webhook-Secret` header. The secret comes from `PAYMENT_WEBHOOK_SECRET`; with `UMMM_SECURITY_STRICT=true` the app refuses to start when it is blank, under 16 characters or the default `dev`.

Everything else is protected. `PATCH /api/v1/documents/{id}/verification` needs DOCUMENT_VERIFY.
New guest endpoints must be added to this table and to `SecurityConfig` in the same pull request, with a test that they reject a request with no token.

## Dev1: password self-service

| Method | Path | Access | Notes |
|---|---|---|---|
| POST | `/api/v1/me/change-password` | signed in | `{oldPassword, newPassword, otpToken}`; otpToken purpose `CHANGE_PASSWORD` for the account's own email; 204 |
| POST | `/api/v1/auth/forgot-password` | public | `{email}`; always 204 so emails cannot be probed |
| POST | `/api/v1/auth/reset-password` | public | `{email, newPassword, otpToken}`; otpToken purpose `PASSWORD_RESET` for that email; 204 |

Password rule: at least 8 characters with a letter and a digit. No endpoint changes a registered email or phone number (FR-ACC-04).
Known limit until the real OTP service: a verified otpToken can be reused until it expires.

## Rate limits (per client IP)

Over the limit: 429 with code `TOO_MANY_REQUESTS`, the common error shape and a `Retry-After` header (seconds).

| Rule | Requests | Default limit |
|---|---|---|
| auth | POST `/api/v1/auth/login`, `/auth/forgot-password`, `/auth/reset-password` (one shared counter) | 10 per minute |
| otp-send | POST `/api/v1/otp/send` | 10 per 10 minutes |
| otp-verify | POST `/api/v1/otp/verify` | 10 per minute |
| public-forms | POST `/api/v1/enquiries`, `/enquiries/duplicate-check`, `/enquiries/status`, `/enquiries/{refNo}/start-application` | 20 per minute |

Settings: `ummm.rate-limit.enabled`, `auth-per-minute`, `otp-send-per-ten-minutes`, `otp-verify-per-minute`, `public-form-per-minute`.
Counters are in memory per instance and reset on restart. Behind a reverse proxy, set `server.forward-headers-strategy` so the real client IP is used.
Per-email and per-phone OTP limits (resend cooldown, attempt limit) live in the OTP service.
A module that adds a new public POST endpoint (for example the chatbot) asks Dev1 to add a rule.

## Real OTP (ummm.otp.stub-enabled=false)

- `POST /api/v1/otp/send` generates a random 6-digit code, stores only its hash, and delivers it through `NotificationApi.send` with the template code `otp-verification` (the notification sender adds `-email` or `-sms` and `.txt` itself, so the files are `otp-verification-email.txt` and `otp-verification-sms.txt`). Template parameters: `otp`, `purposeText`, `validMinutes`.
- - Template codes passed to `NotificationApi.send` never include the channel or the `.txt` extension.
- A code expires after 10 minutes, works once, and locks after 5 wrong attempts. A new send replaces the previous code.
- Limits per email or phone (a phone is compared by its last 9 digits): one send per 60 seconds, 5 sends per hour. Over the limit: 429.
- If the message cannot be delivered: 503, and the code is cancelled so the person can try again at once.
- Every failed verification returns the same message: `Invalid or expired OTP code`.
- The otpToken returned by `/otp/verify` is still valid until it expires (30 minutes), even after use. Making the token itself single-use is a later task.
- Settings: `ummm.otp.code-minutes`, `max-attempts`, `resend-cooldown-seconds`, `max-sends-per-hour`, `token-minutes`, `email-template`, `sms-template` (both default to `otp-verification`).

## Applicant accounts (ummm.applicant-account.stub-enabled=false)

`ApplicantAccountApi.createFromApplication(refNo)` is called by the application module at submit (return value not needed).
- Reads the email from `EnquiryApi.contact(refNo)` and the name from `EnquiryApi.get(refNo)`.
- Creates an APPLICANT user_account (no roles) with a random 12-character temporary password, stored hashed. Links the reference number in `applicant_account`.
- Sends the template code `applicant-credentials` through `NotificationApi` (the sender adds `-email` and `.txt`, so the file is `applicant-credentials-email.txt`) with `name`, `email`, `temporaryPassword`, `loginUrl`.
- Same reference number twice: same account, one email. A second application from the same email reuses the account and sends no new password.
- An email that belongs to a staff account is never reused: returns null and logs a warning.
- A failed email does not fail the submission. The account is kept and the applicant uses forgot password.
- Returns null (nothing created) when the enquiry has no email.

## Must change password (FR-ACC-02, 03)

`POST /api/v1/auth/login` now also returns `mustChangePassword` (boolean). It is `true` for applicant accounts created with a temporary password and for staff created by an administrator, and it becomes `false` after `/me/change-password` or `/auth/reset-password`.
The backend only reports the flag and does not block other calls. The frontend must send the user to the change-password screen when it is `true`.

## Dev2 - IIT course API, public portal, enquiry
| Method | Path | Access | Request / response |
|---|---|---|---|
| GET | `/courses` | public | search programmes (live from IIT) |
| GET | `/courses/{id}` | public | programme details |
| GET | `/courses/{id}/documents` | public | mandatory + optional documents |
| GET | `/courses/{id}/fees, /payment-structures, /intakes` | public | fee types, payment options, intakes |
| POST | `/enquiries/duplicate-check` | public | `{email,phone,otpToken?}` (or `X-Otp-Token`) -> `{exactMatch,sharedContactDetected,otpRequired,matchedRefNo,existingDetails}`; personal details returned only with valid OTP for that email/phone |
| POST | `/enquiries` | public | form fields (title, firstName, middleName, lastName, ageGroup `18_OR_OVER`\|`UNDER_18`, source, phone, email, helpMessage, programme, preferredContactMethod), entryPath, contactConsent, marketingConsent, emailOtpToken, phoneOtpToken -> {refNo} |
| POST | `/enquiries/status` | public | `{refNo,otpToken}` (`ENQUIRY_STATUS`) -> status |
| POST | `/enquiries/{refNo}/start-application` | public + OTP | `{otpToken}` (`START_APPLICATION`) -> `{refNo,applicationUrl}` (`/apply?refNo=...&otpToken=...`) |
| GET | `/enquiries` | internal | search behind EnquiryApi.search (used by Dev5 manager list). Filters: source, programme, entryPath, status, year, intake |
| GET | `/enquiries/{refNo}` | ENQUIRY_VIEW | one enquiry: refNo, status, entryPath, programme, source, title, firstName, middleName, lastName, ageGroup, helpMessage |
| GET | `/enquiries/{refNo}/contact` | internal | email, phone, preferredContactMethod, guardian, consents (contactConsent, marketingConsent, guardianConsent) |
| POST | `/enquiries/staff` | ENQUIRY_CREATE_STAFF | walk-in, phone or event enquiry |
| PATCH | `/enquiries/{refNo}/status` | internal | used by Dev4 and Dev5 |
| PATCH | `/enquiries/{refNo}/programme` | internal | match programme after IIT outage |
| GET | `/enquiries/statistics` | ENQUIRY_VIEW | counts by event, campaign or source |

## Dev3 - Leads, offers, all communication
| Method | Path | Access | Request / response |
|---|---|---|---|
| GET | `/leads` | LEAD_MANAGE | filters: mine, stage, priority, year, intake |
| GET, PATCH | `/leads/{id}` | LEAD_MANAGE | view; change stage/priority |
| GET, POST | `/leads/{id}/follow-ups` | LEAD_MANAGE | {type,time,outcome} |
| POST | `/leads/{id}/mark-successful` | LEAD_MANAGE | sends application link email |
| GET | `/offers/review-queue` | OFFER_ISSUE | applications ready for review |
| POST | `/offers` | OFFER_ISSUE | {applicationId,templateId} manual issue; publishes OfferIssued |
| GET | `/offers/{applicationId}` | applicant, staff | view offer |
| GET, POST, PUT | `/offer-templates` | OFFER_TEMPLATE_MANAGE | offer letter templates |
| POST | `/notifications/send` | internal | {to,channel,templateCode,params} -> {messageId} |
| GET, POST | `/messages` | MESSAGE_SEND | counsellor email + history (Sent/Pending/Failed) |
| POST | `/messages/{id}/retry` | MESSAGE_SEND | retry failed |
| GET, PUT | `/admin/reminder-rules` | TEMPLATE_MANAGE | waiting periods |
| POST | `/chatbot/sessions, /chatbot/sessions/{id}/messages` | public | FAQ chatbot; handover with reason |
| GET | `/chatbot/sessions` | CHAT_REVIEW | review; open the enquiry |
| GET | `/reports/engagement` | REPORT_VIEW | ?from&to&format=json|xlsx|pdf |
| GET | `/me/overview` | applicant | enquiries, application, offer, payment, messages |

## Dev4 - Application, documents, payment, events, campaigns
| Method | Path | Access | Request / response |
|---|---|---|---|
| POST | `/applications` | link token, otpToken or applicant | start, prefilled from enquiry |
| GET, PUT | `/applications/{id}` | owner, APPLICATION_REVIEW | read/edit; edit refused after offer issued |
| POST | `/applications/{id}/submit` | owner | confirm + privacy notice + guardian consent; creates account |
| GET | `/applications` | APPLICATION_REVIEW | newest first, paged (`page` from 0, `size` up to 100); filters: `status` (DRAFT\|SUBMITTED), `documentCompletion` (NOT_STARTED\|INCOMPLETE\|COMPLETE), `refNo` (part of the reference); items {id, refNo, status, documentStatus, programme, createdAt, submittedAt} |
| POST | `/applications` | link token, otpToken or applicant | start, prefilled from enquiry; if the enquiry already has an application, returns that one (same shape) |
| PATCH | `/applications/{id}/status` | internal | used by Dev5 for rejection |
| GET | `/applications/{id}/requirements` | owner, staff | documents, fees, payment conditions |
| GET | `/applications/{id}/documents` | owner, staff | checklist with statuses |
| POST | `/applications/{id}/documents` | owner | upload or mark Upload Later (multipart) |
| PUT | `/documents/{docId}` | owner | replacement upload |
| PATCH | `/documents/{docId}/verification` | DOCUMENT_VERIFY | {status VERIFIED|UNCLEAR,remarks}; UNCLEAR publishes DocumentRejected |
| GET | `/documents/{docId}/file` | owner, staff | download the stored file |
| GET | `/applications/{id}/payment` | owner (X-Link-Token or X-Otp-Token), APPLICATION_REVIEW | {applicationId, refNo, option, status NOT_PAID\|PENDING\|PAID, reference, paidAt}; NOT_PAID until an option is chosen |
| POST | `/applications/{id}/payment/option` | owner (token headers) | {option FULL\|INSTALMENT} -> status PENDING; can change until PAID; 409 if still a draft or already PAID |
| POST | `/payments/webhook` | header `X-Webhook-Secret`, no JWT | {applicationId, reference, result PAID\|FAILED}; PAID records it, publishes PaymentPaid and calls RegistrationApi.start; a repeated PAID changes nothing; 401 wrong secret, 404 no option chosen yet |
| GET, POST, PUT | `/events` | EVENT_MANAGE | events |
| GET | `/sources` | public | optional `?cmp=CODE` -> {sources[{code,name}], events[{id,name}], campaigns[{code,name}], campaign}; `campaign` is the campaign of the code, or null |
| GET, POST | `/events` | EVENT_MANAGE | list (latest first) / create {name, eventDate, location, description, programmeCodes[]} |
| GET, PUT | `/events/{id}` | EVENT_MANAGE | one event with registeredCount and attendedCount / edit |
| GET, POST | `/events/{id}/participants` | EVENT_MANAGE | list / register {refNo}; 409 if already registered |
| PATCH | `/events/{id}/participants/{refNo}` | EVENT_MANAGE | {attended true or false} |
| GET | `/sources` | any | source list for forms |
| GET, POST, PUT | `/campaigns` | CAMPAIGN_MANAGE | campaigns + tracking code |
| GET, POST | `/campaigns/{id}/metrics` | CAMPAIGN_MANAGE | spend and revenue rows {recordedOn, spend, revenue, note}; several rows per campaign are added up |
| GET, POST | `/events/{id}/metrics` | EVENT_MANAGE | same, for an event |
| GET | `/dashboard/marketing` | REPORT_VIEW | campaigns[{code, name, spend, revenue, roi, leads, costPerLead}], events[{name, spend, revenue, roi, registeredCount, attendedCount}]; leads and costPerLead are null until DEV02 counts enquiries per campaign |

## Dev5 - Assignment, audit, manager console, registration
| Method | Path | Access | Request / response |
|---|---|---|---|
| GET, POST, PUT | `/counsellor-groups` | GROUP_MANAGE | groups |
| POST | `/counsellor-groups/{id}/members` | GROUP_MANAGE | add counsellors/marketing officers |
| POST | `/assignments/auto` | internal | {refNo,programmeCode} -> {counsellorId} |
| PUT | `/assignments/{refNo}` | ASSIGN_OVERRIDE | {counsellorId,reason} |
| GET | `/assignments/{refNo}/history` | ENQUIRY_VIEW | automatic + manual changes |
| GET | `/workload` | WORKLOAD_VIEW | per-counsellor counts + assigned enquiries |
| GET | `/manager/enquiries, /manager/enquiries/export.csv` | ENQUIRY_VIEW, ENQUIRY_EXPORT | filtered list (EnquiryApi.search) and CSV |
| GET, PATCH | `/flags` | FLAG_REVIEW | shared-contact review: keep separate or link |
| POST | `/flags` | internal | raised by Dev2 |
| POST | `/rejections` | ENQUIRY_REJECT | {entityType,refNo,reason (required)} |
| GET | `/audit-logs` | AUDIT_VIEW | filters: actor, action, refNo, from, to |
| GET | `/course-config` | COURSE_CONFIG_VIEW | latest config + lastUpdated |
| PUT | `/course-config/{courseId}` | COURSE_CONFIG_EDIT | admin overrides |
| POST | `/registration/start` | internal | called by Dev4 when payment PAID |
| PATCH | `/registration/{applicationId}` | REGISTRATION_MANAGE | physical docs verified, IIT ID, partner ID |
| GET | `/registration, /students/{applicationId}` | REGISTRATION_MANAGE | registration + student status |
| GET | `/course-config/iit-status` | COURSE_CONFIG_VIEW | {showBanner,lastFailureAt,reason} |

