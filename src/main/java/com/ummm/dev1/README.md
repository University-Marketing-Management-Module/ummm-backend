# Dev1 - Security, accounts, drafts, recipient rules

Your backend folder: `backend/src/main/java/com/ummm/dev1/` | frontend: `frontend/src/dev1/` | migrations: `backend/src/main/resources/db/migration/dev1/` (file names `V101__...`, `V102__...`; each number once, never edit a merged file) | branches: `dev1/<feature>`.

## 1. Your requirements
RTE-15; ACC-01, 02, 03, 04, 06, 07, 08; APP-03, 04, 06, 15; COM-06, 07. Supports ENQ-04 (OTP). No FR number (SRS section): JWT login and abuse protection (2.6), configuration layer (1.1, 1.3), retention and backup (1.3, 4).

## 2. Your modules and tables
- `identity` - tables: user_account, role, permission, role_permission, user_role, otp_record, applicant_account, identity_consent, identity_record, application_draft, form_config, message_template
- `retention` - tables: retention_archive

Link to other modules only with plain columns (refNo / applicationId). No foreign keys across modules.

## 3. Tasks
| Task | FRs (SRS numbers) | What to build |
|---|---|---|
| T1 Authentication | SRS 2.6 | JWT login/refresh for staff and applicants, password hashing, role claims, login + forgot-password screens |
| T2 Roles and RBAC | RTE-15; SRS 1.3 | Role/permission tables, @RequirePermission, screens to create/enable/disable roles, staff CRUD |
| T3 OTP service | ENQ-04, ACC-04 (supports) | send/verify, expiry, attempt limit, resend cooldown, returns otpToken |
| T4 Abuse protection | SRS 2.6 | Rate limits per IP/phone/email on public endpoints, OTP throttling, CAPTCHA hook |
| T5 Applicant accounts | ACC-01, 02, 03, 06 | Create account on submission, generate credentials, admin-created accounts, guest access by refNo |
| T6 Account self-service | ACC-04 | Change password with OTP; NO endpoint to change email/phone |
| T7 Identity consent | ACC-07, 08, APP-03, 04, 15 | First-login consent screen, privacy notice, consent record, NIC/passport only after consent, encrypted storage |
| T8 Draft storage | APP-06 | Drafts as JSON keyed by refNo (Dev4's form uses this) |
| T9 Admin configuration | SRS 1.1, 1.3 | Forms and message templates per source institution (reminder periods belong to Dev3) |
| T10 Recipient rules | COM-06, 07 | Guardian if under 18 until consent; block campaign messages without marketing consent |
| T11 Retention and backup | SRS 1.3, 2.2 step 23 | Daily job: archive + delete after 12 months via each module's RetentionApi; authorised restore |

## 4. Classes to create
Every module has `api/ controller/ service/ repository/ entity/ dto/` (create `mapper/` or `enums/` only if needed). Only `api/` may be used by other modules. Inside your module use plain `@Service` classes; make an interface only for what is in `api/`.

### identity
```
controller/: AuthController, RoleController, StaffController, OtpController, DraftController, IdentityConsentController, AdminConfigController (forms + message templates), RecipientController, ApplicantAdminController
service/: AuthService, JwtService, RoleService, StaffService, OtpService, RateLimitFilter, ApplicantAccountService, IdentityService (encrypt NIC/passport), DraftService, TemplateService, RecipientService, plus *ApiImpl classes for every interface in api/
entity/: UserAccount, Role, Permission, OtpRecord, ApplicantAccount, IdentityConsent, IdentityRecord, ApplicationDraft, FormConfig, MessageTemplate
api/: OtpApi, RecipientApi, DraftApi, ApplicantAccountApi, TemplateApi (already stubbed)
```

### retention
```
controller/: RetentionController (archive list, restore)
service/: RetentionJob (@Scheduled daily), RetentionService - calls shared RetentionApi of enquiry, lead, application
entity/: RetentionArchive
```

Also owns shared/ (config, exception, response, enums, events, security, permissions), backend/pom.xml and application.yml.

## 5. Screens (frontend/src/dev1/<module>/)
login, forgot/reset password, change password, roles, staff accounts, identity consent (first login), admin forms and templates, retention restore

## 6. HTTP APIs you expose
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

## 7. Java API you give (stubs already in each module's `api/`)
OtpApi, RecipientApi, DraftApi, ApplicantAccountApi, TemplateApi, JWT/@RequirePermission, common package

## 8. What you need from others
EnquiryApi.contact (Dev2); NotificationApi (Dev3) for credentials/OTP delivery; AuditApi (Dev5); RetentionApi implemented by Dev2, Dev3, Dev4
Inject their interface (example: `private final AssignmentApi assignmentApi;` from `com.ummm.dev5.routing.api`). Stubs return sample data from week 1.

## 9. Events
listens: none. publishes: none.
Events are in `com.ummm.shared.events.Events`; publish with `ApplicationEventPublisher`, listen with `@EventListener`.

## 10. Audit
Call `AuditApi.log(actor, action, entityType, refNo, details)` (Dev5) for every state-changing action. No own log table.

## 11. DO NOT change
- Do not read/write enquiry, application or lead tables - use RetentionApi. Do not change another dev's migrations.
- Other developers' folders, entities, repositories, migrations.
- `shared/` (Dev1 owns; change by pull request approved by all five).
- Signatures in any `api/` package without telling every caller.
- The architecture test (`ArchitectureTest`) fails the build if you import another module's non-`api` class.

## 12. Working rules
- Comment every class and public method: purpose, who calls it, FR covered (e.g. `// FR-ENQ-04`).
- Small pull requests; merge `develop` into your branch daily; build + tests must pass.
- Tests only for your module: service tests + one controller test per endpoint; mock IIT, OTP, webhook, mail.
- Commits: `feat(enquiry): add duplicate check`, `fix(payment): ...`.
