# Dev4 - Application, documents, payment, events, campaigns

Your backend folder: `backend/src/main/java/com/ummm/dev4/` | frontend: `frontend/src/dev4/` | migrations: `backend/src/main/resources/db/migration/dev4/` (file names `V401__...`, `V402__...`; each number once, never edit a merged file) | branches: `dev4/<feature>`.

## 1. Your requirements
APP-01, 02, 05, 08 to 14, 16, 17, 19; PAY-05 (record payment); EVT-01, 02, 05, 06; CFG-02. No FR number: campaigns and dashboards (SRS 1.3; campaign source in ENQ-06).

## 2. Your modules and tables
- `application` - tables: application, application_document, document_verification
- `payment` - tables: payment_status
- `marketing` - tables: event, campaign, source_type

Link to other modules only with plain columns (refNo / applicationId). No foreign keys across modules.

## 3. Tasks
| Task | FRs (SRS numbers) | What to build |
|---|---|---|
| T1 Application start | APP-01, 02 | Open from email link / Start Application / account; prefill via EnquiryApi |
| T2 Personal + course details | APP-05 | Address, country, branch, programme, intake, study mode (CourseApi) |
| T3 Requirements resolver | CFG-02 | Documents, fees, payment conditions from CourseApi |
| T4 Upload + checklist | APP-08, 09, 10 | Checklist, upload, Upload Later, size limits, later uploads |
| T5 Verification + re-upload | APP-16, 17 | Staff verify, VERIFIED/UNCLEAR, rejected list, replacements; publish DocumentRejected |
| T6 Submission | APP-11, 13, 14, 19 | Confirm, privacy notice, guardian consent, submit, ApplicantAccountApi.createFromApplication, DraftApi.markSubmitted, publish ApplicationSubmitted |
| T7 Editing | APP-12 | Editable until OfferIssued, then locked |
| T8 Payment status | PAY-05 (record payment) | NOT_PAID/PENDING/PAID; full or instalment; webhook; call RegistrationApi.start when PAID; publish PaymentPaid |
| T9 Events | EVT-01, 02, 06 | Event CRUD; counts via EnquiryApi.statistics |
| T10 Source tracking | EVT-05 | web, social media, event, walk-in, telephone, campaign (SourceApi) |
| T11 Campaigns | SRS 1.3, ENQ-06 | Campaign CRUD, ?cmp= code, enquiries per campaign |
| T12 Dashboards | SRS 1.3 | Enquiry -> application -> student conversion |

## 4. Classes to create
Every module has `api/ controller/ service/ repository/ entity/ dto/` (create `mapper/` or `enums/` only if needed). Only `api/` may be used by other modules. Inside your module use plain `@Service` classes; make an interface only for what is in `api/`.

### application
```
api/: ApplicationApi (stubbed)
controller/: ApplicationController, DocumentController
service/: ApplicationService, RequirementsResolver, DocumentService, ApplicationApiImpl, ApplicationRetentionApiImpl (implements shared RetentionApi), OfferIssuedListener (locks editing); publishes ApplicationSubmitted, DocumentRejected
entity/: Application, ApplicationDocument, DocumentVerification
```

### payment
```
api/: PaymentApi (stubbed)
controller/: PaymentController, PaymentWebhookController
service/: PaymentService, PaymentApiImpl; calls RegistrationApi.start; publishes PaymentPaid
entity/: ApplicationPayment
```

### marketing
```
api/: SourceApi (stubbed)
controller/: EventController, CampaignController, SourceController, DashboardController
service/: EventService, CampaignService, SourceApiImpl, DashboardService
entity/: MarketingEvent, Campaign, SourceOption
```

## 5. Screens (frontend/src/dev4/<module>/)
application form (phase 1+2), document checklist/upload, application status, staff document verification, applicant payment status, events, campaigns, marketing dashboard

## 6. HTTP APIs you expose
| Method | Path | Access | Request / response |
|---|---|---|---|
| POST | `/applications` | link token, otpToken or applicant | start, prefilled from enquiry |
| GET, PUT | `/applications/{id}` | owner, APPLICATION_REVIEW | read/edit; edit refused after offer issued |
| POST | `/applications/{id}/submit` | owner | confirm + privacy notice + guardian consent; creates account |
| GET | `/applications` | APPLICATION_REVIEW | filters: status, documentCompletion |
| PATCH | `/applications/{id}/status` | internal | used by Dev5 for rejection |
| GET | `/applications/{id}/requirements` | owner, staff | documents, fees, payment conditions |
| GET | `/applications/{id}/documents` | owner, staff | checklist with statuses |
| POST | `/applications/{id}/documents` | owner | upload or mark Upload Later (multipart) |
| PUT | `/documents/{docId}` | owner | replacement upload |
| PATCH | `/documents/{docId}/verification` | DOCUMENT_VERIFY | {status VERIFIED|UNCLEAR,remarks}; UNCLEAR publishes DocumentRejected |
| GET | `/applications/{id}/payment` | owner, staff | payment status + option |
| POST | `/applications/{id}/payment/option` | owner | {option FULL|INSTALMENT} |
| POST | `/payments/webhook` | signed, no JWT | payment result from provider |
| GET, POST, PUT | `/events` | EVENT_MANAGE | events |
| GET | `/sources` | any | source list for forms |
| GET, POST, PUT | `/campaigns` | CAMPAIGN_MANAGE | campaigns + tracking code |
| GET | `/dashboard/marketing` | REPORT_VIEW | enquiries, applications, students per campaign/event |

## 7. Java API you give (stubs already in each module's `api/`)
ApplicationApi, PaymentApi, SourceApi, RetentionApi (applications), ApplicationSubmitted, DocumentRejected, PaymentPaid events

## 8. What you need from others
EnquiryApi, CourseApi (Dev2); DraftApi, ApplicantAccountApi, OtpApi (Dev1); NotificationApi via events (Dev3); RegistrationApi (Dev5); AuditApi
Inject their interface (example: `private final AssignmentApi assignmentApi;` from `com.ummm.dev5.routing.api`). Stubs return sample data from week 1.

## 9. Events
publishes: ApplicationSubmitted, DocumentRejected, PaymentPaid. listens: OfferIssued
Events are in `com.ummm.shared.events.Events`; publish with `ApplicationEventPublisher`, listen with `@EventListener`.

## 10. Audit
Call `AuditApi.log(actor, action, entityType, refNo, details)` (Dev5) for every state-changing action. No own log table.

## 11. DO NOT change
- Never send email yourself (events -> Dev3). Never call IIT directly (CourseApi). Own the whole document lifecycle.
- Other developers' folders, entities, repositories, migrations.
- `shared/` (Dev1 owns; change by pull request approved by all five).
- Signatures in any `api/` package without telling every caller.
- The architecture test (`ArchitectureTest`) fails the build if you import another module's non-`api` class.

## 12. Working rules
- Comment every class and public method: purpose, who calls it, FR covered (e.g. `// FR-ENQ-04`).
- Small pull requests; merge `develop` into your branch daily; build + tests must pass.
- Tests only for your module: service tests + one controller test per endpoint; mock IIT, OTP, webhook, mail.
- Commits: `feat(enquiry): add duplicate check`, `fix(payment): ...`.
