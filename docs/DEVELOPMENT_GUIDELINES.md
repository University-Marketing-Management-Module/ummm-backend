# Development guidelines

## Calling another module
```java
// in dev2/enquiry/service/EnquiryService.java
private final AssignmentApi assignmentApi;           // com.ummm.dev5.routing.api
...
Long counsellorId = assignmentApi.autoAssign(refNo, programmeCode);
```
Owner implements the interface in `service/` as `AssignmentApiImpl`. Until then the stub/sample returns fake data.

## Rules
- Use only another module's `api` package. `ArchitectureTest` fails the build otherwise.
- Do not send email/SMS yourself (NotificationApi), call IIT yourself (CourseApi), or write your own audit table (AuditApi).
- Plain `@Service` classes inside a module; an interface only when it is in `api/`.
- DTOs for requests/responses; never return entities from controllers.
- Validate input with Bean Validation; errors use the common `ApiError` shape.
- Staff endpoints: `@RequirePermission(Permissions.X)`. Every state change: `AuditApi.log(...)`.
- Comment each class/method: purpose, callers, FR number.

## Git
- Branches `devN/feature-name` from `develop`; pull request to `develop`; owner of touched files reviews (CODEOWNERS).
- Small PRs, merge `develop` into your branch daily. `main` only at sprint end.
- Commits: `feat(enquiry): ...`, `fix(payment): ...`, `docs: ...`, `test: ...`.

## Changing shared things
`shared/`, any `api/` interface, `Events`, `API_CONTRACT.md`: pull request approved by the owner and every caller. Announce in the group before merging.

## Tests
Per module: service tests plus one controller test per endpoint. Mock IIT (WireMock), OTP, webhook, mail. Test names mention the FR id.

## Week 1 checklist
- [ ] Everyone runs the setup in README.md
- [ ] Each dev reviews their `api/` stubs and signatures in API_CONTRACT.md
- [ ] Dev2 WireMock IIT mock on port 9090
- [ ] Dev1 real JWT + `@RequirePermission`
- [ ] Dev5 `AuditApi` working (others call it from the start)
