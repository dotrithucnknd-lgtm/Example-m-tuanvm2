# Export Redesign User Stories and Acceptance Criteria

## 1. Scope
This document defines user stories and acceptance criteria for:
1. Export Management
2. Export List
3. Export Form Creation
4. Export Detail

Current baseline in codebase:
1. Statuses: `DRAFT`, `APPROVED`, `COMPLETED`
2. Key routes: `/export`, `/exports`, `/export/create`, `/exports/{id}`, `/api/exports`

Target workflow for redesign:
1. `DRAFT`
2. `SCREENING`
3. `BLOCKED`
4. `PENDING_APPROVAL`
5. `APPROVED`
6. `CUSTOMS_FILING`
7. `READY_TO_SHIP`
8. `SHIPPED`
9. `COMPLETED`
10. `CANCELLED`

## 2. Personas
1. Warehouse Staff
2. Warehouse Manager
3. Compliance Officer
4. Admin

## 3. Export Management
### US-MGMT-01
As a Warehouse Manager, I want to see total export pipeline by status so that I can prioritize daily work.

Acceptance criteria:
1. Given user opens Export Management, when page loads, then dashboard shows count cards per status.
2. Given data exists, when user clicks a status card, then system navigates to Export List with that status pre-filtered.
3. Given no orders in a status, when page loads, then card count is `0` and still clickable.

### US-MGMT-02
As a Compliance Officer, I want a queue of blocked exports so that I can resolve compliance exceptions quickly.

Acceptance criteria:
1. Given blocked orders exist, when user opens management page, then a "Blocked Queue" section appears sorted by `due_at asc`.
2. Given an order is blocked, when expanded, then UI shows reason code, failed rule, owner, and SLA due date.
3. Given SLA overdue, when listed, then row is highlighted as critical.

### US-MGMT-03
As a Manager, I want a "My team workload" panel so that I can rebalance assignment.

Acceptance criteria:
1. Given manager role, when opening management page, then panel shows open exceptions by assignee.
2. Given user clicks an assignee, then list view opens with `owner_user_id` filter.
3. Given no open exceptions, then panel shows empty state with guidance text.

## 4. Export List
### US-LIST-01
As Warehouse Staff, I want fast filtering and saved views so that I can avoid repetitive search setup.

Acceptance criteria:
1. Given list page, when user applies filters and clicks "Save View", then system stores view with name and owner.
2. Given saved views exist, when user selects a view, then filters and sort are restored.
3. Given user has default view, when list page reloads, then system applies default automatically.

### US-LIST-02
As Compliance Officer, I want risk and exception columns so that I can triage without opening detail.

Acceptance criteria:
1. Given list rows, then table includes `risk_level`, `exception_count`, and `next_action`.
2. Given order has open exception, then `next_action` is populated and clickable.
3. Given no exception, then `next_action` shows `-`.

### US-LIST-03
As Manager, I want bulk actions so that I can process many orders at once.

Acceptance criteria:
1. Given at least 2 rows selected, when role has permission, then bulk action bar is enabled.
2. Given bulk submit action, when executed, then only eligible rows succeed and others return per-row error.
3. Given mixed result, when action completes, then UI shows summary `success/failed` and downloadable error CSV.

### US-LIST-04
As Staff, I want stable pagination and sorting so that I can work on large datasets.

Acceptance criteria:
1. Given list request, when sorted by any allowed field, then response keeps deterministic order (`created_date`, `id` fallback).
2. Given filters changed, when query runs, then page resets to `0`.
3. Given query exceeds timeout threshold, then system returns error with retry suggestion and correlation id.

## 5. Export Form Creation
### US-FORM-01
As Staff, I want wizard-based form creation so that I can fill export data with fewer mistakes.

Acceptance criteria:
1. Given new order flow, when entering each step, then required fields are validated before moving next.
2. Given mandatory field missing, when user clicks next, then inline error appears near field.
3. Given user saves draft, then partial data is persisted and editable later.

### US-FORM-02
As Staff, I want auto-fill from partner/product master data so that data entry is faster.

Acceptance criteria:
1. Given partner selected, when value changes, then partner address/tax metadata auto-fills.
2. Given product selected, then HS code, unit, default package info auto-fill from master.
3. Given master data missing required classification, then row shows warning and cannot submit.

### US-FORM-03
As Compliance Officer, I want dynamic required fields by destination and mode so that filing is compliant.

Acceptance criteria:
1. Given destination country and mode are selected, then rule engine marks required fields/documents.
2. Given country requires extra document, when user submits without it, then submission is blocked.
3. Given rule set updated by admin, then next form load uses latest active rules.

### US-FORM-04
As Manager, I want template import CSV/XML so that I can create orders in bulk.

Acceptance criteria:
1. Given CSV/XML file uploaded, when mapping is valid, then preview grid shows parsed rows and errors.
2. Given any required field missing, then import cannot submit until corrected.
3. Given import success, then created order ids are returned with link to detail.

## 6. Export Detail
### US-DETAIL-01
As any export role, I want a timeline of status transitions so that I can trace full process.

Acceptance criteria:
1. Given order detail page, when loaded, then timeline shows each transition with timestamp and actor.
2. Given transition has note, then note is visible in event item.
3. Given no transition yet beyond draft, then timeline still includes initial draft event.

### US-DETAIL-02
As Compliance Officer, I want per-check logs and screening hits so that I can justify release decisions.

Acceptance criteria:
1. Given screening failed, when opening compliance tab, then failed checks and hit details are visible.
2. Given manual override occurs, then system requires reason and captures audit event.
3. Given order is released from block, then detail page shows who released and why.

### US-DETAIL-03
As Staff, I want document versioning so that I can manage revised customs papers safely.

Acceptance criteria:
1. Given upload new version of same doc type, then system increments version number.
2. Given user downloads document list, then latest version is marked clearly.
3. Given required doc is missing, then status cannot move to `READY_TO_SHIP`.

### US-DETAIL-04
As Manager, I want action buttons to follow status policy so that users cannot perform invalid transitions.

Acceptance criteria:
1. Given current status, then only valid actions are enabled.
2. Given invalid action request via API, then server returns `409` with reason code.
3. Given order is `COMPLETED` or `CANCELLED`, then page is read-only except audit/document download.

## 7. Non-Functional Acceptance
1. Every status change must generate one timeline event and one audit log row.
2. List API with 100 rows must respond under 2 seconds in normal load profile.
3. Compliance checks must be replayable with same input snapshot and deterministic output.
4. Every API error must return `code`, `message`, `correlationId`, and `details`.

