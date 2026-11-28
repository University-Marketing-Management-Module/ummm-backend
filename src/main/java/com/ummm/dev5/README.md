# Dev5 - Assignment, audit, manager console, registration

Your backend folder: `backend/src/main/java/com/ummm/dev5/` | frontend: `frontend/src/dev5/` | migrations: `backend/src/main/resources/db/migration/dev5/` (file names `V501__...`, `V502__...`; each number once, never edit a merged file) | branches: `dev5/<feature>`.

## 1. Your requirements
RTE-01, 02, 03, 09, 10, 11, 12, 13, 14; APP-18; ENQ-10, 11, 12; EVT-03, 04; CFG-03, 04, 05, 06; PAY-06. No FR number: audit log, registration department checks (SRS 1.3, 2.2 step 21).

## 2. Your modules and tables
- `routing` - tables: counsellor_group, group_member, assignment, assignment_history, enquiry_flag, rejection
- `audit` - tables: audit_log
- `registration` - tables: registration, student_id_map, config_snapshot

Link to other modules only with plain columns (refNo / applicationId). No foreign keys across modules.

## 3. Tasks
| Task | FRs (SRS numbers) | What to build |
|---|---|---|
| T1 Course-based groups | RTE-13 | Groups, counsellors and marketing officers |
| T2 Auto-assignment | RTE-01, 02 | Group by programme, fewest current enquiries; publish EnquiryAssigned |
| T3 Manual override | RTE-03 | Marketing Head reassigns, change recorded |
| T4 Workload | RTE-11, 12 | Per-counsellor counters, workload + assigned views |
| T5 Assignment history | RTE-14 | Automatic/manual assignments with staff, date, changes |
| T6 Manager enquiry list | ENQ-12 | Filter source/programme/entry path/status via EnquiryApi.search; CSV |
| T7 Shared-contact review | ENQ-11 | Receive FlagApi.raise; keep separate or link |
| T8 Rejection, no cancel | RTE-09, 10, APP-18 | Reason mandatory + audit; status via EnquiryApi/ApplicationApi; NO cancel endpoint |
| T9 Staff-entered enquiries | EVT-03, 04 | Event/walk-in/phone screen; SourceApi.events; EnquiryApi.createByStaff |
| T10 Audit log | ENQ-10; SRS 1.3 | AuditApi.log implemented by AuditService, audit APIs, searchable viewer |
| T11 Course configuration | CFG-03, 05, 06 | Latest config + last-updated; admin update |
| T12 IIT failure notice | CFG-04 | Listen IitApiFailed, banner, notify staff via NotificationApi |
| T13 Registration | PAY-06; SRS 2.2 step 21 | Start registration, IIT + partner IDs, student status, Registration Department screens; publish StudentRegistered |

## 4. Classes to create
Every module has `api/ controller/ service/ repository/ entity/ dto/` (create `mapper/` or `enums/` only if needed). Only `api/` may be used by other modules. Inside your module use plain `@Service` classes; make an interface only for what is in `api/`.

### routing
```
api/: AssignmentApi, FlagApi (stubbed)
controller/: CounsellorGroupController, AssignmentController, WorkloadController, ManagerEnquiryController (CSV), FlagController, RejectionController
service/: GroupService, AssignmentService, AssignmentApiImpl, FlagApiImpl, RejectionService; publishes EnquiryAssigned, Reassigned
entity/: CounsellorGroup, GroupMember, Assignment, AssignmentHistory, EnquiryFlag, Rejection
```

### audit
```
api/: AuditApi (stubbed)
controller/: AuditController
service/: AuditService, AuditApiImpl
entity/: AuditLog
```

### registration
```
api/: RegistrationApi (stubbed)
controller/: RegistrationController, CourseConfigController
service/: RegistrationService, RegistrationApiImpl, IitApiFailedListener; publishes StudentRegistered
entity/: Registration, StudentIdMap, ConfigSnapshot
```

## 5. Screens (frontend/src/dev5/<module>/)
counsellor groups, workload, manual reassign, manager enquiry list, shared-contact review, staff-entered enquiry, rejection, audit viewer, course configuration, registration department screens

## 6. HTTP APIs you expose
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

## 7. Java API you give (stubs already in each module's `api/`)
AuditApi, AssignmentApi, RegistrationApi, FlagApi, EnquiryAssigned/Reassigned, StudentRegistered

## 8. What you need from others
EnquiryApi, CourseApi (Dev2); ApplicationApi, PaymentApi, SourceApi (Dev4); NotificationApi (Dev3); roles/permissions (Dev1)
Inject their interface (example: `private final AssignmentApi assignmentApi;` from `com.ummm.dev5.routing.api`). Stubs return sample data from week 1.

## 9. Events
publishes: EnquiryAssigned, Reassigned, StudentRegistered. listens: IitApiFailed
Events are in `com.ummm.shared.events.Events`; publish with `ApplicationEventPublisher`, listen with `@EventListener`.

## 10. Audit
Call `AuditApi.log(actor, action, entityType, refNo, details)` (Dev5) for every state-changing action. No own log table.

## 11. DO NOT change
- Only you write the audit log. No cancel endpoints for visitors/applicants. Keep AuditApi.log signature stable.
- Other developers' folders, entities, repositories, migrations.
- `shared/` (Dev1 owns; change by pull request approved by all five).
- Signatures in any `api/` package without telling every caller.
- The architecture test (`ArchitectureTest`) fails the build if you import another module's non-`api` class.

## 12. Working rules
- Comment every class and public method: purpose, who calls it, FR covered (e.g. `// FR-ENQ-04`).
- Small pull requests; merge `develop` into your branch daily; build + tests must pass.
- Tests only for your module: service tests + one controller test per endpoint; mock IIT, OTP, webhook, mail.
- Commits: `feat(enquiry): add duplicate check`, `fix(payment): ...`.
