# GrowthRadar API

**Intelligent Business Opportunity Discovery Platform**

GrowthRadar helps agencies and freelancers discover local businesses likely to need digital services (website redesign, SEO, CRM, automation). It automates discovery, website auditing, opportunity scoring, and outreach — all in one workflow.

---

## Workflow

```
Create Campaign → Discover Businesses → Audit Websites → Score Opportunities
      → Generate Reports → Manage Leads → Outreach → Convert Customer
```

---

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Runtime | Java 21 |
| Framework | Spring Boot 3.2 |
| Persistence | Spring Data JPA + PostgreSQL 16 |
| Migrations | Flyway |
| Workflows | Temporal |
| Mapping | MapStruct |
| Docs | SpringDoc OpenAPI (Swagger UI) |
| Build | Maven |
| Containers | Docker + Docker Compose |
| Testing | JUnit 5 + Mockito |

---

## Architecture

**Modular Monolith** — single deployable Spring Boot application with strict module boundaries. Each module owns its entities, repositories, services, controllers, and DTOs.

```
com.growthradar
├── common          # BaseEntity, ApiResponse, GlobalExceptionHandler, Constants
├── config          # JPA, Jackson, Swagger, Async, Clock, Temporal configs
├── campaign        # Campaign CRUD + lifecycle (Draft → Running → Completed)
├── business        # Discovered business entities and status management
├── discovery       # Multi-provider business discovery (Google Places, CSV, Mock)
├── audit           # Website audit orchestration (Playwright integration point)
├── scoring         # Opportunity scoring engine with breakdown by dimension
├── report          # PDF/HTML report generation
├── outreach        # Message queuing, templates, follow-up tracking
├── workflow        # Temporal workflow + activity definitions and stubs
├── analytics       # Dashboard and per-campaign analytics
└── security        # Auth placeholder (JWT/OAuth2 ready)
```

---

## Module Summary

### campaign
Manages the full campaign lifecycle. A campaign defines the search criteria (keywords + locations) and orchestrates the entire discovery pipeline.

**Statuses:** `DRAFT → RUNNING → PAUSED / STOPPED / COMPLETED / FAILED`

### business
Represents a single discovered business. Tracks status through the pipeline and stores the final opportunity score and tier.

**Statuses:** `DISCOVERED → AUDITING → AUDITED → SCORED → QUALIFIED / DISQUALIFIED → CONTACTED → CONVERTED`

### discovery
Strategy pattern for pluggable data providers. `DiscoveryProvider` interface with three implementations:
- `MockProvider` — generates fake data for local dev (available)
- `GooglePlacesProvider` — architecture stub (not implemented)
- `CsvProvider` — architecture stub (not implemented)

### audit
Stores website audit results. Architecture is ready for Playwright/headless browser integration. Tracks ~15 signals: performance, SEO, mobile-friendliness, SSL, contact forms, CMS detection.

### scoring
Weighted scoring across 6 dimensions (max 100 points). Classifies leads as `HOT (≥70)`, `WARM (≥40)`, or `COLD`. Rules are defined in `ScoringRules` and ready for database-driven configuration.

### workflow
Temporal workflow orchestrates the full pipeline as a durable, distributed process:
`DiscoveryActivity → AuditActivity → ScoringActivity → ReportActivity → OutreachActivity`

### outreach
Tracks message history across channels (Email, SMS, LinkedIn, Manual). Supports follow-up scheduling and status tracking through to conversion.

---

## API Endpoints

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/campaigns` | Create campaign |
| GET | `/api/v1/campaigns` | List campaigns |
| GET | `/api/v1/campaigns/{id}` | Get campaign |
| PUT | `/api/v1/campaigns/{id}` | Update campaign (DRAFT only) |
| POST | `/api/v1/campaigns/{id}/start` | Start campaign |
| POST | `/api/v1/campaigns/{id}/pause` | Pause campaign |
| POST | `/api/v1/campaigns/{id}/stop` | Stop campaign |
| DELETE | `/api/v1/campaigns/{id}` | Delete campaign |
| GET | `/api/v1/businesses` | List businesses |
| GET | `/api/v1/businesses/{id}` | Get business |
| PATCH | `/api/v1/businesses/{id}/status` | Update business status |
| POST | `/api/v1/discovery/campaigns/{id}/discover` | Trigger discovery |
| GET | `/api/v1/discovery/providers` | List available providers |
| GET | `/api/v1/audits` | List audits |
| GET | `/api/v1/audits/{id}` | Get audit |
| POST | `/api/v1/audits/businesses/{id}/initiate` | Initiate audit |
| GET | `/api/v1/reports` | List reports |
| GET | `/api/v1/reports/{id}` | Get report |
| POST | `/api/v1/reports` | Request report generation |
| GET | `/api/v1/analytics/dashboard` | Dashboard stats |
| GET | `/api/v1/analytics/campaigns/{id}` | Campaign analytics |

**Swagger UI:** `http://localhost:8080/api/swagger-ui`

---

## Running Locally

### Prerequisites
- Docker + Docker Compose
- Java 21 + Maven (for local development without Docker)

### Option 1: Full Docker stack

```bash
cd growth-radar-api
docker compose up -d
```

Services:
- API: http://localhost:8080/api
- Swagger: http://localhost:8080/api/swagger-ui
- Temporal UI: http://localhost:8088
- PostgreSQL: localhost:5432

### Option 2: Local Maven (requires external PostgreSQL + Temporal)

```bash
# Start dependencies only
docker compose up -d postgres temporal temporal-ui

# Run the API
mvn spring-boot:run
```

### Environment variables

| Variable | Default | Description |
|----------|---------|-------------|
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5432` | PostgreSQL port |
| `DB_NAME` | `growthradar` | Database name |
| `DB_USERNAME` | `growthradar` | DB user |
| `DB_PASSWORD` | `growthradar` | DB password |
| `TEMPORAL_HOST` | `localhost` | Temporal server host |
| `TEMPORAL_PORT` | `7233` | Temporal server port |
| `SERVER_PORT` | `8080` | API server port |

---

## Running Tests

```bash
mvn test
```

---

## Project Structure

```
src/
├── main/
│   ├── java/com/growthradar/
│   │   ├── GrowthRadarApplication.java
│   │   ├── common/
│   │   │   ├── config/MapperConfig.java
│   │   │   ├── constants/Constants.java
│   │   │   ├── dto/{ApiResponse, ErrorResponse}.java
│   │   │   ├── entity/BaseEntity.java
│   │   │   ├── enums/OpportunityTier.java
│   │   │   ├── exception/GlobalExceptionHandler.java
│   │   │   └── util/PageRequestBuilder.java
│   │   ├── config/
│   │   │   ├── AsyncConfig, ClockConfig, JacksonConfig
│   │   │   ├── JpaConfig, SwaggerConfig, TemporalConfig
│   │   ├── campaign/   # entity, dto, enums, repo, mapper, service, controller
│   │   ├── business/   # entity, dto, enums, repo, mapper, service, controller
│   │   ├── discovery/  # provider interface + 3 impls, dto, service, controller
│   │   ├── audit/      # entity, dto, enums, repo, service, controller
│   │   ├── scoring/    # dto, rules, service
│   │   ├── report/     # entity, dto, enums, repo, service, controller
│   │   ├── outreach/   # entity, enums, repo, service
│   │   ├── workflow/   # CampaignWorkflow + Impl + 5 activity pairs
│   │   ├── analytics/  # dto, service, controller
│   │   └── security/   # SecurityConfig placeholder
│   └── resources/
│       ├── application.yml
│       └── db/migration/V1__initial_schema.sql
└── test/
    └── java/com/growthradar/
        └── campaign/CampaignServiceTest.java
```

---

## Future Roadmap

### Phase 1 — Core Pipeline
- [ ] Google Places API integration (`GooglePlacesProvider`)
- [ ] CSV upload provider (`CsvProvider`)
- [ ] Playwright/headless browser website auditing
- [ ] Real scoring algorithm (weighted multi-dimensional)

### Phase 2 — Reports & Outreach
- [ ] PDF report generation (iText or Jasper)
- [ ] HTML report templates (Thymeleaf)
- [ ] Email outreach integration (SendGrid / Mailgun)
- [ ] Follow-up automation with Temporal scheduling

### Phase 3 — Platform
- [ ] JWT authentication (Spring Security + OAuth2)
- [ ] Multi-tenant workspace support
- [ ] User management and RBAC
- [ ] Webhook notifications

### Phase 4 — Intelligence
- [ ] AI-powered audit summary generation
- [ ] Predictive opportunity scoring
- [ ] Competitor analysis signals
- [ ] Real-time lead scoring updates

### Phase 5 — Scale
- [ ] S3/GCS report storage
- [ ] Rate limiting and API quotas
- [ ] Observability (OpenTelemetry, Grafana)
- [ ] Kubernetes deployment manifests
