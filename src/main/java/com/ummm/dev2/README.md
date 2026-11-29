# Dev2 - IIT course API, public portal, enquiry

Your backend folder: `backend/src/main/java/com/ummm/dev2/` | frontend: `frontend/src/dev2/` | migrations: `backend/src/main/resources/db/migration/dev2/` (file names `V201__...`, `V202__...`; each number once, never edit a merged file) | branches: `dev2/<feature>`.

## 1. Your requirements
PORT-01 to 04; ENQ-01 to 09; RTE-08; APP-07; PAY-04; CFG-01

## 2. Your modules and tables
- `catalog` - tables: (none - IIT data is read live, no permanent copy)
- `enquiry` - tables: enquiry, enquiry_guardian, pending_programme_match

Link to other modules only with plain columns (refNo / applicationId). No foreign keys across modules.

## 3. Tasks
| Task | FRs (SRS numbers) | What to build |
|---|---|---|
| T1 IIT client + mock | CFG-01 | IIT client (URL, auth, timeout, retry). WireMock mock on DAY 1 |
| T2 Course APIs | APP-07, PAY-04 | courses, documents, fees, payment-structures, intakes. No permanent copy of IIT data |
| T3 Public portal | PORT-01, 02 | Home, programme search + detail from IIT data |
| T4 Entry path | PORT-03, 04, RTE-08 | Only the two choices; no entry requirement blocks an enquiry; Start Application via refNo + OTP |
| T5 Enquiry form | ENQ-01, 02 (SRS 3.2 fields) | Fields, validation, help note, 12-month deletion note. No NIC/passport/birthday/address/results/documents |
| T6 Duplicate matching | ENQ-02 | Same email+phone: use existing or new details; shared-contact cases -> FlagApi.raise (Dev5) |
| T7 Consent, OTP, submit | ENQ-03, 04, 05 | Consent gate, OtpApi for both channels, unique refNo, confirmation; AssignmentApi.autoAssign only for 'I need a counsellor' |
| T8 Stored data | ENQ-06 | entry path, source, consent, campaign id, event id |
| T9 Under-18 | ENQ-07 | Guardian fields, parent-submitted enquiry |
| T10 IIT-down fallback | ENQ-08 | Free-text/blank programme, matched later (publish IitApiFailed) |
| T11 Status tracking | ENQ-09 | refNo + OTP, no account |

## 4. Classes to create
Every module has `api/ controller/ service/ repository/ entity/ dto/` (create `mapper/` or `enums/` only if needed). Only `api/` may be used by other modules. Inside your module use plain `@Service` classes; make an interface only for what is in `api/`.

### catalog
```
api/: CourseApi (stubbed)
controller/: CourseController
service/: IitClient (interface), IitHttpClient (URL, auth, timeout, retry), IitMockConfig (WireMock stubs, port 9090), CourseApiImpl; publishes IitApiFailed
```

### enquiry
```
api/: EnquiryApi (stubbed)
controller/: EnquiryController, PortalController (entry path, start-application)
service/: EnquiryService, DuplicateCheckService, EnquiryStatusService, EnquiryApiImpl, EnquiryRetentionApiImpl (implements shared RetentionApi)
entity/: Enquiry, EnquiryGuardian, PendingProgrammeMatch
```

## 5. Screens (frontend/src/dev2/<module>/)
home, programme search/detail, entry-path page, enquiry form, OTP verify, confirmation, status tracking

## 6. HTTP APIs you expose
| Method | Path | Access | Request / response |
|---|---|---|---|
| GET | `/courses` | public | search programmes (live from IIT) |
| GET | `/courses/{id}` | public | programme details |
| GET | `/courses/{id}/documents` | public | mandatory + optional documents |
| GET | `/courses/{id}/fees, /payment-structures, /intakes` | public | fee types, payment options, intakes |
| POST | `/enquiries/duplicate-check` | public | {email,phone} -> existing details or none |
| POST | `/enquiries` | public | form fields (title, firstName, middleName, lastName, ageGroup `18_OR_OVER`\|`UNDER_18`, source, phone, email, helpMessage, programme, preferredContactMethod), entryPath, contactConsent, marketingConsent, emailOtpToken, phoneOtpToken -> {refNo} |
| POST | `/enquiries/status` | public | {refNo,otpToken} -> status |
| POST | `/enquiries/{refNo}/start-application` | public + OTP | -> {applicationUrl} |
| GET | `/enquiries` | internal | search behind EnquiryApi.search (used by Dev5 manager list). Filters: source, programme, entryPath, status, year, intake |
| GET | `/enquiries/{refNo}` | ENQUIRY_VIEW | one enquiry: refNo, status, entryPath, programme, source, title, firstName, middleName, lastName, ageGroup, helpMessage |
| GET | `/enquiries/{refNo}/contact` | internal | email, phone, preferredContactMethod, guardian, consents (contactConsent, marketingConsent, guardianConsent) |
| POST | `/enquiries/staff` | ENQUIRY_CREATE_STAFF | walk-in, phone or event enquiry |
| PATCH | `/enquiries/{refNo}/status` | internal | used by Dev4 and Dev5 |
| PATCH | `/enquiries/{refNo}/programme` | internal | match programme after IIT outage |
| GET | `/enquiries/statistics` | ENQUIRY_VIEW | counts by event, campaign or source |

## 7. Java API you give (stubs already in each module's `api/`)
CourseApi, EnquiryApi (get, contact, search, createByStaff, updateStatus, statistics), RetentionApi (enquiries), IitApiFailed event, EnquiryCreated event

## 8. What you need from others
OtpApi (Dev1); AssignmentApi, FlagApi, AuditApi (Dev5); SourceApi (Dev4)
Inject their interface (example: `private final AssignmentApi assignmentApi;` from `com.ummm.dev5.routing.api`). Stubs return sample data from week 1.

## 9. Events
publishes: EnquiryCreated, IitApiFailed
Events are in `com.ummm.shared.events.Events`; publish with `ApplicationEventPublisher`, listen with `@EventListener`.

## 10. Audit
Call `AuditApi.log(actor, action, entityType, refNo, details)` (Dev5) for every state-changing action. No own log table.

## 11. DO NOT change
- Nobody else calls IIT - only you. Do not store course data permanently. Keep EnquiryApi signatures stable.
- Other developers' folders, entities, repositories, migrations.
- `shared/` (Dev1 owns; change by pull request approved by all five).
- Signatures in any `api/` package without telling every caller.
- The architecture test (`ArchitectureTest`) fails the build if you import another module's non-`api` class.

## 12. Working rules
- Comment every class and public method: purpose, who calls it, FR covered (e.g. `// FR-ENQ-04`).
- Small pull requests; merge `develop` into your branch daily; build + tests must pass.
- Tests only for your module: service tests + one controller test per endpoint; mock IIT, OTP, webhook, mail.
- Commits: `feat(enquiry): add duplicate check`, `fix(payment): ...`.
