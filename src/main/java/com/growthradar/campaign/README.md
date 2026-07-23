# Campaign Module

The first and core module of GrowthRadar. A Campaign is the entry point
for everything — discovery, enrichment, scoring, reporting, and outreach
all start with a Campaign.

---

## Responsibility

Manage the full lifecycle of a Campaign aggregate: creation, state transitions,
and readiness for the discovery workflow.

This module does NOT:
- Discover businesses
- Call external APIs
- Run Temporal workflows (it only *launches* them via an abstraction)

---

## Package Structure

```
campaign/
├── controller/          HTTP layer — accepts, validates, delegates
│   └── CampaignController
│
├── application/         Use-case orchestration — coordinates domain + infra
│   ├── CampaignService              (interface)
│   ├── CampaignServiceImpl          (implementation)
│   ├── CampaignWorkflowLauncher     (interface — port to workflow engine)
│   └── TemporalCampaignWorkflowLauncher  (placeholder impl)
│
├── domain/              Business rules live here — no Spring, no JPA leakage
│   ├── Campaign                     (aggregate root — JPA entity + domain behaviour)
│   ├── CampaignCriteria             (value object — @Embeddable)
│   └── CampaignStatus               (enum — lifecycle states)
│
├── repository/          Persistence port
│   └── CampaignRepository           (Spring Data JPA)
│
├── dto/                 API contract — records, immutable
│   ├── CreateCampaignRequest
│   ├── CampaignResponse
│   ├── CampaignSummaryResponse
│   └── CampaignCriteriaDto
│
├── mapper/              Entity ↔ DTO translation (MapStruct)
│   └── CampaignMapper
│
├── event/               Domain events (immutable records)
│   ├── CampaignCreatedEvent
│   └── CampaignStartedEvent
│
├── validator/           Business-level validation beyond @Valid
│   └── CampaignValidator
│
└── exception/           Module-specific exceptions
    ├── CampaignNotFoundException
    └── InvalidCampaignStateException
```

---

## Dependency Flow

```
CampaignController
      ↓  (calls)
CampaignService (interface)
      ↓  (implemented by)
CampaignServiceImpl
      ↓  (uses)
  ├── CampaignValidator         ← business-rule checks
  ├── Campaign.create()         ← domain factory — entity owns creation
  ├── Campaign.start()          ← domain method — entity owns state transitions
  ├── CampaignRepository        ← persistence
  ├── CampaignWorkflowLauncher  ← port to Temporal (DI, not direct dep)
  └── ApplicationEventPublisher ← Spring events
```

**Forbidden:**
- `CampaignController` → `CampaignRepository` (skip the service)
- Business logic in `CampaignServiceImpl` (must delegate to `Campaign` entity)

---

## Domain Rules (enforced inside Campaign entity)

| Operation  | Allowed From States        | Error If Not     |
|------------|----------------------------|------------------|
| `start()`  | DRAFT, PAUSED              | 409 Conflict     |
| `pause()`  | RUNNING                    | 409 Conflict     |
| `resume()` | PAUSED                     | 409 Conflict     |
| `complete()` | RUNNING, PAUSED          | 409 Conflict     |
| `fail()`   | RUNNING, PAUSED            | 409 Conflict     |
| `cancel()` | DRAFT, RUNNING, PAUSED     | 409 Conflict     |
| `updateName/Criteria()` | DRAFT only     | 409 Conflict     |

---

## API Endpoints

| Method | Path                          | Status | Description              |
|--------|-------------------------------|--------|--------------------------|
| POST   | `/api/v1/campaigns`           | 201    | Create campaign (DRAFT)  |
| GET    | `/api/v1/campaigns`           | 200    | List all (summaries)     |
| GET    | `/api/v1/campaigns/{id}`      | 200    | Get full campaign        |
| POST   | `/api/v1/campaigns/{id}/start`  | 204  | DRAFT → RUNNING          |
| POST   | `/api/v1/campaigns/{id}/pause`  | 204  | RUNNING → PAUSED         |
| POST   | `/api/v1/campaigns/{id}/cancel` | 204  | → CANCELLED              |

---

## Database

Campaign is stored in the `campaign` table.
`CampaignCriteria` fields are embedded directly: `category`, `location`, `radius_km`.
`max_businesses` column maps to `CampaignCriteria.maxResults`.

Migrations:
- `V1__initial_schema.sql` — created original table
- `V2__refactor_campaign_criteria.sql` — adds embedded criteria columns, drops keyword/location element-collection tables

---

## Running Locally (with Docker Postgres)

```bash
# 1. Start the database
docker-compose up -d postgres

# 2. Run with local profile (connects to localhost:5432)
./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# 3. Swagger UI
open http://localhost:8080/swagger-ui
```

---

## Future Extension Points

| What                          | Where to extend                       |
|-------------------------------|---------------------------------------|
| New lifecycle state           | Add to `CampaignStatus` + update Campaign guards |
| Kafka events                  | Replace `ApplicationEventPublisher` with Kafka producer in `CampaignServiceImpl` |
| Real Temporal launch          | Implement `TemporalCampaignWorkflowLauncher.startCampaignWorkflow()` |
| Pagination on list            | Add `Page<CampaignSummaryResponse> getAllPaged(Pageable)` to service |
| Campaign search/filter        | Add `@Query` methods to `CampaignRepository` |
| Campaign duplication guard    | Use `existsByNameIgnoreCase` in `CampaignValidator` |
