# Marketing metrics and campaign codes (DEV04)

## Campaign tracking code (`?cmp=`)
A campaign link carries its code, for example:

    https://portal.example/enquiry?cmp=OPEN-DAY-2027

Rules (implemented in `CampaignCode`):
- 3 to 30 characters.
- Only `A-Z`, `0-9` and `-`.
- Must start and end with a letter or digit (no leading or trailing `-`).
- Links may be written in lower case. The code is trimmed and converted to upper case before it is checked or stored.
- The code is unique per campaign (`campaign.code`). An unknown or invalid `cmp` is ignored: the enquiry is still accepted, without a campaign.
- Good: `OPEN-DAY-2027`, `FB-AD-01`. Bad: `-ABC`, `AB`, `open day`, `AB_C`.

## Inputs
| Input | Where it comes from |
|---|---|
| spend, revenue | `performance_metric` rows entered by staff (all rows of the campaign or event are added up) |
| enquiries (leads) | counted per campaign / event / source from enquiries (EnquiryApi.statistics) |
| applications | counted from the application table |
| students | counted from registrations (later sprint) |

## Formulas
All results are rounded to 2 decimals (half up). If the divisor is zero the result is "not available" (null; the dashboard shows "-").

| Metric | Formula | Example |
|---|---|---|
| Cost per lead | spend / leads | 1000 / 4 = 250.00 |
| Conversion rate (%) | converted / base x 100 | 50 / 200 x 100 = 25.00 |
| ROI (%) | (revenue - spend) / spend x 100 | (1500 - 1000) / 1000 x 100 = 50.00 |

Conversion rate is used for each step of the funnel:
- enquiry to application: base = enquiries, converted = applications
- application to student: base = applications, converted = students

A negative ROI means the campaign lost money (for example revenue 500, spend 1000 gives -50.00).

## Tables
- `performance_metric` (V409): spend and revenue for one campaign or one event (exactly one of the two).
- `event_participant` (V409): who registered for or attended an event (`ref_no` is the enquiry reference, no foreign key to another module).