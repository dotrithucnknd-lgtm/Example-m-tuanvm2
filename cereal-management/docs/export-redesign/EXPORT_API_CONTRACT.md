# Export API Contract (v2)

## 1. Overview
This contract defines new APIs to cover:
1. Export Management dashboard
2. Export List with saved views and bulk actions
3. Export Form creation with validation and screening
4. Export Detail with timeline, compliance, documents, customs filing

Base path: `/api/v2/exports`

Roles:
1. `WAREHOUSE_STAFF`
2. `WAREHOUSE_MANAGER`
3. `COMPLIANCE_OFFICER`
4. `ADMIN`

## 2. Shared Rules
1. Content type: `application/json` except file upload endpoint.
2. Pagination query: `page`, `size`, `sortField`, `sortDir`.
3. Every response includes `correlationId` (header `X-Correlation-Id`).
4. Optimistic lock: write endpoints accept `version`.

Standard error body:
```json
{
  "code": "EXPORT_INVALID_TRANSITION",
  "message": "Cannot move from DRAFT to COMPLETED",
  "details": [
    "Allowed transitions: DRAFT -> SCREENING/PENDING_APPROVAL/CANCELLED"
  ],
  "correlationId": "0dbe4a29-4b7c-4ef4-9d78-6f4d8a3b72df"
}
```

## 3. Export Management
### GET `/api/v2/exports/management/summary`
Purpose: load cards and queue panels.

Permissions: `WAREHOUSE_MANAGER`, `COMPLIANCE_OFFICER`, `ADMIN`

Response:
```json
{
  "statusCounts": {
    "DRAFT": 12,
    "SCREENING": 9,
    "BLOCKED": 3,
    "PENDING_APPROVAL": 4,
    "APPROVED": 7,
    "CUSTOMS_FILING": 2,
    "READY_TO_SHIP": 5,
    "SHIPPED": 10,
    "COMPLETED": 18
  },
  "blockedQueue": [
    {
      "exportId": 81,
      "exportCode": "EXP-20260306-00081",
      "reasonCode": "SANCTIONS_MATCH",
      "severity": "HIGH",
      "ownerUserId": 23,
      "dueAt": "2026-03-07T10:00:00Z"
    }
  ],
  "workloadByAssignee": [
    {
      "userId": 23,
      "fullName": "Nguyen Van A",
      "openExceptionCount": 5
    }
  ]
}
```

## 4. Export List
### GET `/api/v2/exports`
Purpose: list exports with search and advanced filters.

Query params:
1. `keyword`
2. `status`
3. `riskLevel`
4. `ownerUserId`
5. `destinationCountry`
6. `hasOpenException`
7. `fromDate`
8. `toDate`
9. `page`
10. `size`
11. `sortField` (`createdDate`, `exportCode`, `riskScore`, `status`)
12. `sortDir` (`asc`, `desc`)

Response:
```json
{
  "content": [
    {
      "id": 81,
      "exportCode": "EXP-20260306-00081",
      "partner": "ABC Foods",
      "warehouse": "WH-HCM",
      "status": "BLOCKED",
      "riskLevel": "HIGH",
      "riskScore": 86.5,
      "exceptionCount": 2,
      "nextAction": "Resolve sanctions hit",
      "createdDate": "2026-03-06T09:15:10Z",
      "createdBy": "staff01",
      "readOnly": false,
      "version": 3
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 153,
  "totalPages": 8
}
```

### POST `/api/v2/exports/saved-views`
Purpose: save list filter preset.

Request:
```json
{
  "viewName": "Blocked High Risk",
  "isDefault": true,
  "filters": {
    "status": ["BLOCKED"],
    "riskLevel": ["HIGH", "CRITICAL"],
    "hasOpenException": true
  },
  "sortField": "createdDate",
  "sortDir": "desc"
}
```

### GET `/api/v2/exports/saved-views`
Purpose: list current user saved views.

### POST `/api/v2/exports/bulk/actions`
Purpose: run bulk workflow actions.

Request:
```json
{
  "action": "SUBMIT_FOR_APPROVAL",
  "exportIds": [81, 82, 83],
  "comment": "Daily batch submit",
  "versionMap": {
    "81": 3,
    "82": 1,
    "83": 7
  }
}
```

Response:
```json
{
  "successCount": 2,
  "failedCount": 1,
  "results": [
    {"exportId": 81, "status": "SUCCESS"},
    {"exportId": 82, "status": "SUCCESS"},
    {"exportId": 83, "status": "FAILED", "code": "EXPORT_INVALID_TRANSITION", "message": "Current status COMPLETED"}
  ]
}
```

## 5. Export Form Creation
### POST `/api/v2/exports`
Purpose: create export draft.

Request:
```json
{
  "partnerId": 10,
  "warehouseId": 2,
  "exportDate": "2026-03-06",
  "destinationCountry": "US",
  "destinationPort": "Los Angeles",
  "incoterm": "FOB",
  "transportMode": "SEA",
  "currencyCode": "USD",
  "items": [
    {
      "productId": 101,
      "quantity": 1200,
      "unitPrice": 22.5,
      "hsCode": "10063090",
      "eccnCode": null
    }
  ]
}
```

Response:
```json
{
  "id": 81,
  "exportCode": "EXP-20260306-00081",
  "status": "DRAFT",
  "version": 0
}
```

### POST `/api/v2/exports/{id}/validate`
Purpose: run dynamic validation by country/mode/rules.

Response:
```json
{
  "valid": false,
  "errors": [
    {"field": "items[0].hsCode", "code": "REQUIRED", "message": "HS code is required for destination US"},
    {"field": "documents.COMMERCIAL_INVOICE", "code": "MISSING_REQUIRED_DOC", "message": "Commercial invoice is required"}
  ],
  "warnings": [
    {"field": "items[0].eccnCode", "code": "MISSING_OPTIONAL", "message": "ECCN missing, screening confidence reduced"}
  ]
}
```

### POST `/api/v2/exports/{id}/screen`
Purpose: run sanctions/license/document/customs pre-check.

Response:
```json
{
  "status": "BLOCKED",
  "riskLevel": "HIGH",
  "riskScore": 91.3,
  "checkSummary": {
    "passed": 3,
    "failed": 1,
    "warnings": 0
  },
  "exceptions": [
    {
      "exceptionId": 550,
      "exceptionCode": "SANCTIONS_MATCH",
      "severity": "HIGH",
      "message": "Matched denied party list"
    }
  ]
}
```

## 6. Export Detail
### GET `/api/v2/exports/{id}`
Purpose: detail aggregate for header and tabs.

Response:
```json
{
  "id": 81,
  "exportCode": "EXP-20260306-00081",
  "status": "BLOCKED",
  "riskLevel": "HIGH",
  "riskScore": 91.3,
  "partner": {"id": 10, "name": "ABC Foods"},
  "warehouse": {"id": 2, "name": "WH-HCM"},
  "totalQuantity": 1200,
  "currentExceptionCount": 2,
  "assignedTo": {"userId": 23, "fullName": "Nguyen Van A"},
  "createdBy": "staff01",
  "createdDate": "2026-03-06T09:15:10Z",
  "version": 3
}
```

### GET `/api/v2/exports/{id}/timeline`
Purpose: status/action timeline.

### GET `/api/v2/exports/{id}/compliance-checks`
Purpose: check logs and screening hits.

### GET `/api/v2/exports/{id}/exceptions`
Purpose: exception queue in detail tab.

### POST `/api/v2/exports/{id}/exceptions/{exceptionId}/resolve`
Purpose: resolve one exception.

Request:
```json
{
  "resolutionNote": "Confirmed false positive after manual review",
  "version": 2
}
```

### POST `/api/v2/exports/{id}/documents`
Purpose: upload document.

Content type: `multipart/form-data`

Parts:
1. `file`
2. `docType`
3. `isRequired`
4. `comment`
5. `version`

### GET `/api/v2/exports/{id}/documents`
Purpose: list docs with version.

### POST `/api/v2/exports/{id}/customs-filings`
Purpose: submit customs filing data.

Response:
```json
{
  "filingId": 3001,
  "filingStatus": "SUBMITTED",
  "filingReference": "ITN-X4D-9911",
  "submittedAt": "2026-03-06T10:30:00Z"
}
```

## 7. Workflow Action Endpoints
### POST `/api/v2/exports/{id}/actions/submit-approval`
### POST `/api/v2/exports/{id}/actions/approve`
### POST `/api/v2/exports/{id}/actions/reject`
### POST `/api/v2/exports/{id}/actions/release-block`
### POST `/api/v2/exports/{id}/actions/mark-ready-to-ship`
### POST `/api/v2/exports/{id}/actions/mark-shipped`
### POST `/api/v2/exports/{id}/actions/complete`
### POST `/api/v2/exports/{id}/actions/cancel`

Common request:
```json
{
  "comment": "Approved by manager shift A",
  "version": 3
}
```

Common response:
```json
{
  "id": 81,
  "status": "APPROVED",
  "version": 4,
  "updatedAt": "2026-03-06T10:15:00Z"
}
```

## 8. HTTP Status and Error Mapping
1. `400` invalid request field, enum, or format.
2. `401` unauthenticated.
3. `403` role does not have permission.
4. `404` export/document/exception not found.
5. `409` invalid state transition, optimistic lock fail.
6. `422` business validation fail (missing required doc, inventory short, unresolved exception).
7. `500` unexpected server error.

