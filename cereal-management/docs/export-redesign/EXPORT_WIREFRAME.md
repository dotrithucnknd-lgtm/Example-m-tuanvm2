# Export Wireframes (Text)

## 1. Export Management
```text
+--------------------------------------------------------------------------------------------------+
| Header: Export Management                                                                        |
| Date Range [Today v]   Warehouse [All v]   Team [All v]                                         |
+--------------------------------------------------------------------------------------------------+
| [DRAFT: 12] [SCREENING: 9] [BLOCKED: 3] [PENDING_APPROVAL: 4] [APPROVED: 7] [READY_TO_SHIP: 5] |
| Click card -> open list with pre-filter                                                         |
+--------------------------------------------------------------------------------------------------+
| Left: Blocked Queue                               | Right: Team Workload                         |
| -------------------------------------------------------------------------------------------------|
| # | ExportCode        | Reason         | Due      | User          | Open Exceptions | Overdue    |
| 1 | EXP-20260306-81   | SANCTIONS_HIT  | 07-03    | Nguyen Van A  | 5               | 2          |
| 2 | EXP-20260306-82   | DOC_MISSING    | 08-03    | Tran Thi B    | 3               | 0          |
| [View All Blocked]                                | [Open User Queue]                            |
+--------------------------------------------------------------------------------------------------+
| Bottom KPI: Avg cycle time | Screening pass rate | On-time completion                            |
+--------------------------------------------------------------------------------------------------+
```

## 2. Export List
```text
+----------------------------------------------------------------------------------------------------------------------+
| Header: Export List                                                                                                  |
| Search [Export code / partner / country.....................] [Apply] [Reset]                                       |
| Status [All v] Risk [All v] Owner [All v] Exception [Any v] Date [from - to] Sort [createdDate desc v]            |
| Saved View [Blocked High Risk v] [Save Current View] [Set Default]                                                  |
+----------------------------------------------------------------------------------------------------------------------+
| Bulk Bar (appears when rows selected): [Assign] [Submit Approval] [Run Screening] [Export CSV] [Clear Selection]   |
+----------------------------------------------------------------------------------------------------------------------+
| [] | Export Code       | Partner   | Status   | Risk | Exceptions | Next Action            | Owner       | Updated  |
| [] | EXP-20260306-81   | ABC Food  | BLOCKED  | HIGH | 2          | Resolve sanctions hit  | Nguyen A    | 09:15    |
| [] | EXP-20260306-82   | XYZ Co    | SCREENING| MED  | 0          | Wait screening result  | Tran B      | 09:40    |
| [] | EXP-20260306-83   | LMN Inc   | APPROVED | LOW  | 0          | Generate customs docs  | Le C        | 10:02    |
|                                                                                                                      |
| Row actions: [View] [Edit] [Submit] [Approve] [Complete] (enabled by state + role)                                |
+----------------------------------------------------------------------------------------------------------------------+
| Pagination: << Prev  Page 1/18  Next >>                                                                             |
+----------------------------------------------------------------------------------------------------------------------+
```

## 3. Export Form Creation (Wizard)
```text
+----------------------------------------------------------------------------------------------------------+
| Header: Create Export                                                                                    |
| Step 1 Basic Info | Step 2 Items | Step 3 Compliance | Step 4 Documents | Step 5 Review                |
+----------------------------------------------------------------------------------------------------------+
| Step 1: Basic Info                                                                                       |
| Export Code [auto]  Partner [select]  Warehouse [select]  Export Date [date]                            |
| Destination Country [US v]  Port [Los Angeles]  Incoterm [FOB v]  Transport [SEA v]  Currency [USD]    |
| [Save Draft] [Next]                                                                                      |
+----------------------------------------------------------------------------------------------------------+
| Step 2: Items                                                                                             |
| + Add Row                                                                                                 |
| # | Product [select] | Qty | Unit | HS Code | ECCN | Unit Price | Line Total                            |
| 1 | Rice A           |1200 | kg   |10063090 | -    | 22.50      | 27000                                 |
| [Back] [Save Draft] [Next]                                                                                |
+----------------------------------------------------------------------------------------------------------+
| Step 3: Compliance                                                                                         |
| Auto checks preview: [Sanctions Pending] [License Pass] [Doc Missing: COO]                               |
| [Run Screening] [Resolve Warnings]                                                                         |
| [Back] [Save Draft] [Next]                                                                                |
+----------------------------------------------------------------------------------------------------------+
| Step 4: Documents                                                                                          |
| Required Docs (dynamic): Commercial Invoice, Packing List, COO, SLI                                       |
| Upload area with version badge                                                                             |
| [Generate Template] [Upload] [Back] [Save Draft] [Next]                                                   |
+----------------------------------------------------------------------------------------------------------+
| Step 5: Review & Submit                                                                                    |
| Summary + validation result + risk score                                                                    |
| [Back] [Save Draft] [Submit for Approval]                                                                  |
+----------------------------------------------------------------------------------------------------------+
```

## 4. Export Detail
```text
+----------------------------------------------------------------------------------------------------------------------+
| Header: Export Detail | EXP-20260306-81 | Status: BLOCKED | Risk: HIGH(91.3) | Owner: Nguyen Van A               |
| Actions: [Edit] [Run Screening] [Submit Approval] [Release Block] [Mark Ready] [Mark Shipped] [Complete]          |
+----------------------------------------------------------------------------------------------------------------------+
| KPI Row: Total Qty 1200 | Exceptions 2 | Required Docs 4/5 | Customs Filing: PENDING | Last Update: 10:15               |
+----------------------------------------------------------------------------------------------------------------------+
| Tabs: [Overview] [Timeline] [Compliance] [Documents] [Customs] [Audit]                                              |
+----------------------------------------------------------------------------------------------------------------------+
| Overview tab                                                                                                         |
| Partner | Warehouse | Destination | Incoterm | Transport | Created By | Created Date                               |
| Item table: Product | Qty | Unit | HS | ECCN | Unit Price | Line Total                                               |
+----------------------------------------------------------------------------------------------------------------------+
| Timeline tab                                                                                                         |
| 10:00 Draft created by staff01                                                                                      |
| 10:10 Screening started by system                                                                                   |
| 10:12 Screening failed (SANCTIONS_MATCH)                                                                            |
| 10:13 Blocked and assigned to Nguyen Van A                                                                          |
+----------------------------------------------------------------------------------------------------------------------+
| Compliance tab                                                                                                       |
| Check Type | Result | Severity | Reason | Checked At | Details                                                     |
| SANCTIONS  | FAIL   | HIGH     | Match list US_DENIED_2026 | 10:12 | [Open Hits]                                  |
| Hits panel: matched_name, list_name, score, analyst_comment                                                        |
+----------------------------------------------------------------------------------------------------------------------+
| Documents tab                                                                                                        |
| Doc Type | Latest Version | Status | Required | Uploaded By | Uploaded At | Actions                                  |
| COO      | v1             | MISSING| YES      | -           | -           | [Upload]                                  |
+----------------------------------------------------------------------------------------------------------------------+
| Customs tab                                                                                                          |
| Filing Ref | Status | Submitted At | Accepted At | Rejection Reason | [Submit Filing] [Retry] [Cancel Filing]   |
+----------------------------------------------------------------------------------------------------------------------+
| Audit tab                                                                                                            |
| action_code | actor | old_value | new_value | timestamp | ip                                                     |
+----------------------------------------------------------------------------------------------------------------------+
```

## 5. Mobile Priority Rules
1. Collapse KPI row into swipeable cards.
2. Keep only top 4 filters in list; others move to drawer.
3. In detail view, action buttons become one sticky `Actions` menu.
4. Timeline and compliance tables switch to card layout for readability.

