# Engagement export plan (FR-COM-10)

- Endpoint: `GET /api/v1/reports/engagement?from&to&format=xlsx|pdf`, same `REPORT_VIEW` permission.
- Excel: Apache POI (`poi-ooxml`). One sheet, two columns (measure, value), with the date range on top.
- PDF: OpenPDF. One page with title, date range and the same table.
- Response: `Content-Disposition: attachment; filename=engagement-<from>-<to>.<ext>`.
- Code: an `EngagementExporter` in `dev3/communication/service`, reusing `EngagementService.report`.
- Needs: Dev1 approval for the two `pom.xml` dependencies. The frontend uses the existing `apiBlob`.
- Tests: open the generated file and check the values; refuse an unknown format.
