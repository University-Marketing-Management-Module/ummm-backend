# Architecture

**Modular monolith**: one Spring Boot application, one PostgreSQL database, one Next.js frontend, one repository. Five developers each own a folder (`dev1`..`dev5`) that holds feature modules.

## Module map
| Dev | Modules |
|---|---|
| Dev1 | identity, retention |
| Dev2 | catalog, enquiry |
| Dev3 | communication, lead, offer |
| Dev4 | application, payment, marketing |
| Dev5 | routing, audit, registration |

`shared/` (Dev1): config, exception, response, enums, events, security, permissions, RetentionApi.

## Package pattern
`com.ummm.devN.<module>.<layer>` where layer = `api | controller | service | repository | entity | dto`. Only `api` is visible to other modules. `ArchitectureTest` enforces this on every build.

## How modules talk
1. **Direct call** - inject another module's `api` interface (synchronous, needs an answer).
2. **Event** - publish/listen to `shared.events.Events` (something happened, others react).
3. **Never** - import another module's entity, repository or service; join its tables; add cross-module foreign keys.

| Interface | Owner | Package | Methods |
|---|---|---|---|
| AuditApi | Dev5 | `com.ummm.dev5.audit.api` | log(actor, action, entityType, refNo, details) |
| OtpApi | Dev1 | `com.ummm.dev1.identity.api` | send(channel, target, purpose); verify(channel, target, purpose, code) |
| RecipientApi | Dev1 | `com.ummm.dev1.identity.api` | resolve(refNo, messageType) |
| DraftApi | Dev1 | `com.ummm.dev1.identity.api` | get(refNo); save(refNo, json); markSubmitted(refNo); listUnsubmitted(olderThan) |
| ApplicantAccountApi | Dev1 | `com.ummm.dev1.identity.api` | createFromApplication(refNo) |
| TemplateApi | Dev1 | `com.ummm.dev1.identity.api` | get(templateCode, sourceInstitution) |
| NotificationApi | Dev3 | `com.ummm.dev3.communication.api` | send(to, channel, templateCode, params) |
| OfferApi | Dev3 | `com.ummm.dev3.offer.api` | getByApplication(applicationId) |
| CourseApi | Dev2 | `com.ummm.dev2.catalog.api` | getCourse(id); documents(id); fees(id); paymentStructures(id); intakes(id) |
| EnquiryApi | Dev2 | `com.ummm.dev2.enquiry.api` | get(refNo); contact(refNo); search(filter,page); createByStaff(request); updateStatus(refNo,status); statistics(groupBy) |
| ApplicationApi | Dev4 | `com.ummm.dev4.application.api` | get(applicationId); byRefNo(refNo); updateStatus(applicationId,status); reviewQueue(page) |
| PaymentApi | Dev4 | `com.ummm.dev4.payment.api` | status(applicationId) |
| SourceApi | Dev4 | `com.ummm.dev4.marketing.api` | sources(); events(); campaign(code) |
| AssignmentApi | Dev5 | `com.ummm.dev5.routing.api` | autoAssign(refNo, programmeCode); getAssignee(refNo) |
| FlagApi | Dev5 | `com.ummm.dev5.routing.api` | raise(refNo, otherRefNo, reason) |
| RegistrationApi | Dev5 | `com.ummm.dev5.registration.api` | start(applicationId) |
| RetentionApi | 2,3,4 implement; Dev1 calls | `com.ummm.shared.api` | findInactive(cutoff); export(id); delete(id); restore(payload) |

## Single owners
Dev3 sends all email/SMS. Dev5 writes the audit log. Dev2 is the only caller of the IIT system. Dev1 owns passwords, OTP, JWT, `shared/`.

## Main flow
Enquiry (Dev2) -> EnquiryCreated -> routing assigns counsellor (Dev5) -> lead (Dev3) -> application submitted (Dev4) -> account created (Dev1) -> documents verified (Dev4, DocumentRejected -> notice by Dev3) -> offer issued manually (Dev3, OfferIssued locks editing in Dev4) -> payment (Dev4, PaymentPaid) -> registration + IIT ID (Dev5, StudentRegistered).

## Tech
Spring Boot 3, Spring Security + JWT, Spring Data JPA, Flyway, springdoc-openapi, PostgreSQL, Next.js, React, TypeScript, Tailwind, JUnit 5, ArchUnit, WireMock.
