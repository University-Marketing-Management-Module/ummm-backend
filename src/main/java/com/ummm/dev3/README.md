# Dev3 - Leads, offers, all communication

Your backend folder: `backend/src/main/java/com/ummm/dev3/` | frontend: `frontend/src/dev3/` | migrations: `backend/src/main/resources/db/migration/dev3/` (file names `V301__...`, `V302__...`; each number once, never edit a merged file) | branches: `dev3/<feature>`.

## 1. Your requirements
RTE-05, 06, 07; PAY-01, 02, 03, 05 (options in offer), 07, 08; ACC-05; COM-01, 02, 03, 04, 05, 08, 09, 10, 11, 12. No FR number: lead creation, stages, priority (SRS 1.4, 2.2 step 8).

## 2. Your modules and tables
- `communication` - tables: message_log, reminder_rule, chatbot_conversation, chatbot_faq
- `lead` - tables: lead, follow_up
- `offer` - tables: offer_template, conditional_offer

Link to other modules only with plain columns (refNo / applicationId). No foreign keys across modules.

## 3. Tasks
| Task | FRs (SRS numbers) | What to build |
|---|---|---|
| T1 Notification service | shared | NotificationApi.send(to, channel, templateCode, params) implemented by NotificationSender; email+SMS adapters, console first |
| T2 Counsellor messaging | COM-03 | Email via system, history Sent/Pending/Failed, retry |
| T3 Event messages | COM-01, 11, 12, PAY-08 | Confirmation, unclear-document, offer, payment, registration notices |
| T4 Reminders | COM-02, 04, 05 | No action, unpaid, unfinished draft, post-payment check-in; configurable waiting period |
| T5 FAQ chatbot | COM-08, 09 | Public chatbot, handover with reason, staff review |
| T6 Engagement reports | COM-10 | Messages, delivery rate, reminders, chatbot, escalations; Excel/PDF |
| T7 Lead management | RTE-05, 06; SRS 1.4, 2.2 step 8 | Leads, stages, priorities, year/intake filters, follow-ups |
| T8 Mark successful | RTE-07 | Send application-link email, show sent status |
| T9 Document notification | COM-11 | Listen to DocumentRejected, send notice |
| T10 Offer templates | PAY-03 | Template CRUD by programme/offer type |
| T11 Conditional offers | PAY-01, 02, 03, 05, 07 | Review screen, MANUAL issue only, fees/options from CourseApi, applicant views offer; publish OfferIssued |
| T12 Account overview | ACC-05 | One page reading other modules' APIs |

## 4. Classes to create
Every module has `api/ controller/ service/ repository/ entity/ dto/` (create `mapper/` or `enums/` only if needed). Only `api/` may be used by other modules. Inside your module use plain `@Service` classes; make an interface only for what is in `api/`.

### communication
```
api/: NotificationApi (stubbed)
controller/: NotificationController, MessageController, ChatbotController, ReportController, ReminderRuleController
service/: NotificationApiImpl, NotificationSender, EmailAdapter, SmsAdapter (console first), MessageService, ReminderJob, ChatbotService, EngagementReportService, listeners: DocumentRejectedListener, ApplicationSubmittedListener, PaymentPaidListener, StudentRegisteredListener, IitApiFailed notice via NotificationApi
entity/: MessageLog, ReminderRule, ChatbotConversation, ChatbotFaq
```

### lead
```
controller/: LeadController
service/: LeadService, FollowUpService, EnquiryCreatedListener / EnquiryAssignedListener, LeadRetentionApiImpl (implements shared RetentionApi)
entity/: Lead, FollowUp
```

### offer
```
api/: OfferApi (stubbed)
controller/: OfferController, OfferTemplateController, AccountOverviewController (GET /me/overview)
service/: OfferService, OfferTemplateService, OfferApiImpl (publishes OfferIssued), AccountOverviewService
entity/: OfferTemplate, ConditionalOffer
```

## 5. Screens (frontend/src/dev3/<module>/)
lead list/detail, follow-ups, offer review queue, offer templates, message history, chatbot review, engagement reports, applicant account overview, applicant offer view, chatbot widget

## 6. HTTP APIs you expose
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

## 7. Java API you give (stubs already in each module's `api/`)
NotificationApi, OfferApi, lead/follow-up APIs, OfferIssued event, RetentionApi (leads)

## 8. What you need from others
RecipientApi, TemplateApi, DraftApi.listUnsubmitted (Dev1); CourseApi, EnquiryApi (Dev2); ApplicationApi, PaymentApi (Dev4); AssignmentApi (Dev5); AuditApi
Inject their interface (example: `private final AssignmentApi assignmentApi;` from `com.ummm.dev5.routing.api`). Stubs return sample data from week 1.

## 9. Events
publishes: OfferIssued. listens: EnquiryCreated, EnquiryAssigned, ApplicationSubmitted, DocumentRejected, PaymentPaid, StudentRegistered
Events are in `com.ummm.shared.events.Events`; publish with `ApplicationEventPublisher`, listen with `@EventListener`.

## 10. Audit
Call `AuditApi.log(actor, action, entityType, refNo, details)` (Dev5) for every state-changing action. No own log table.

## 11. DO NOT change
- Only you send email/SMS. Do not build document upload/verification (Dev4). Always call RecipientApi.resolve before non-OTP messages.
- Other developers' folders, entities, repositories, migrations.
- `shared/` (Dev1 owns; change by pull request approved by all five).
- Signatures in any `api/` package without telling every caller.
- The architecture test (`ArchitectureTest`) fails the build if you import another module's non-`api` class.

## 12. Working rules
- Comment every class and public method: purpose, who calls it, FR covered (e.g. `// FR-ENQ-04`).
- Small pull requests; merge `develop` into your branch daily; build + tests must pass.
- Tests only for your module: service tests + one controller test per endpoint; mock IIT, OTP, webhook, mail.
- Commits: `feat(enquiry): add duplicate check`, `fix(payment): ...`.
