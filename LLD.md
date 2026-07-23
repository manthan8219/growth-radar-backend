# GrowthRadar — Low-Level Design (LLD)

> **Document type:** Architecture Blueprint
> **Status:** Approved for implementation
> **Java:** 21 · Spring Boot 3.2 · Temporal 1.23 · PostgreSQL · MapStruct · Lombok

---

## Table of Contents

1. [Architecture Principles](#1-architecture-principles)
2. [Complete Package Structure](#2-complete-package-structure)
3. [Module Designs](#3-module-designs)
   - 3.1 common
   - 3.2 campaign
   - 3.3 business
   - 3.4 discovery
   - 3.5 enrichment
   - 3.6 website
   - 3.7 scoring
   - 3.8 report
   - 3.9 outreach
   - 3.10 workflow
   - 3.11 integration
   - 3.12 analytics
   - 3.13 configuration
4. [Design Patterns Reference](#4-design-patterns-reference)
5. [Dependency Flow Rules](#5-dependency-flow-rules)
6. [UML Diagrams](#6-uml-diagrams)
   - 6.1 Module Dependency Diagram
   - 6.2 Class Relationship — Campaign Module
   - 6.3 Class Relationship — Discovery Module
   - 6.4 Class Relationship — Scoring Module
   - 6.5 Sequence — Create Campaign & Start Workflow
   - 6.6 Sequence — Campaign Workflow (Temporal)
   - 6.7 Sequence — Website Audit Flow
7. [Database → Domain Mapping](#7-database--domain-mapping)
8. [API Surface](#8-api-surface)

---

## 1. Architecture Principles

| Principle | Application |
|-----------|-------------|
| **Package by Feature** | Each feature is a self-contained vertical slice |
| **Dependency Inversion** | Modules depend on interfaces, not implementations |
| **Separation of Concerns** | Controller → AppService → Domain → Repository, strict layering |
| **Rich Domain Model** | Domain objects own behaviour; services orchestrate |
| **Ports & Adapters** | External integrations hidden behind interfaces |
| **Eventual Consistency** | Cross-module communication via domain events |
| **Fail-Fast Validation** | Validate at the API boundary; trust internal contracts |

### Forbidden patterns

- Controller calling Repository directly
- Repository containing business logic
- Static utility classes holding state
- God-service with 20+ methods
- Circular module dependencies

---

## 2. Complete Package Structure

```
com.growthradar
│
├── common/
│   ├── domain/
│   │   ├── AuditableEntity          (abstract @MappedSuperclass)
│   │   └── EntityId                 (generic value-object wrapper)
│   ├── dto/
│   │   ├── ApiResponse<T>           (envelope for all HTTP responses)
│   │   ├── PageResponse<T>          (paginated envelope)
│   │   └── ErrorResponse            (structured error body)
│   ├── event/
│   │   ├── DomainEvent              (marker interface)
│   │   └── DomainEventPublisher     (wraps ApplicationEventPublisher)
│   ├── exception/
│   │   ├── GrowthRadarException     (root unchecked exception)
│   │   ├── ResourceNotFoundException
│   │   ├── BusinessRuleViolationException
│   │   ├── ConflictException
│   │   ├── IntegrationException
│   │   └── GlobalExceptionHandler   (@RestControllerAdvice)
│   └── web/
│       └── CorrelationIdFilter      (MDC tracing per request)
│
├── campaign/
│   ├── controller/
│   │   └── CampaignController
│   ├── application/
│   │   ├── CampaignService          (interface)
│   │   └── CampaignServiceImpl
│   ├── domain/
│   │   ├── Campaign                 (JPA entity + domain behaviour)
│   │   ├── CampaignCriteria         (@Embeddable value object)
│   │   ├── CampaignStatus           (enum)
│   │   └── CampaignId               (value object — wraps UUID)
│   ├── event/
│   │   ├── CampaignCreatedEvent
│   │   ├── CampaignStartedEvent
│   │   ├── CampaignPausedEvent
│   │   └── CampaignCompletedEvent
│   ├── repository/
│   │   └── CampaignRepository       (extends JpaRepository)
│   ├── dto/
│   │   ├── CreateCampaignRequest
│   │   ├── UpdateCampaignRequest
│   │   ├── CampaignResponse
│   │   └── CampaignSummaryResponse
│   ├── mapper/
│   │   └── CampaignMapper           (@Mapper MapStruct)
│   └── exception/
│       ├── CampaignNotFoundException
│       └── InvalidCampaignStateException
│
├── business/
│   ├── controller/
│   │   └── BusinessController
│   ├── application/
│   │   ├── BusinessService          (interface)
│   │   └── BusinessServiceImpl
│   ├── domain/
│   │   ├── Business                 (JPA entity + domain behaviour)
│   │   ├── BusinessStatus           (enum)
│   │   ├── ContactInfo              (@Embeddable)
│   │   └── Location                 (@Embeddable)
│   ├── event/
│   │   ├── BusinessDiscoveredEvent
│   │   └── BusinessEnrichedEvent
│   ├── repository/
│   │   └── BusinessRepository
│   ├── dto/
│   │   ├── BusinessResponse
│   │   └── BusinessSummaryResponse
│   ├── mapper/
│   │   └── BusinessMapper
│   └── exception/
│       └── BusinessNotFoundException
│
├── discovery/
│   ├── controller/
│   │   └── DiscoveryController
│   ├── application/
│   │   ├── DiscoveryService         (interface)
│   │   └── DiscoveryServiceImpl
│   ├── domain/
│   │   ├── DiscoveryRequest         (value object)
│   │   ├── DiscoveryResponse        (value object)
│   │   ├── BusinessCandidate        (value object — raw discovered data)
│   │   └── ProviderType             (enum: GOOGLE_PLACES, OSM, CSV, MOCK)
│   ├── provider/
│   │   ├── DiscoveryProvider        (interface — Strategy)
│   │   ├── GooglePlacesDiscoveryProvider
│   │   ├── OpenStreetMapDiscoveryProvider
│   │   ├── CsvDiscoveryProvider
│   │   ├── MockDiscoveryProvider
│   │   └── DiscoveryProviderFactory (Factory)
│   ├── repository/
│   │   └── DiscoverySessionRepository
│   ├── dto/
│   │   ├── DiscoveryRequestDto
│   │   └── DiscoveryResultDto
│   ├── mapper/
│   │   └── DiscoveryMapper
│   └── exception/
│       ├── DiscoveryException
│       └── UnsupportedProviderException
│
├── enrichment/
│   ├── application/
│   │   ├── EnrichmentService        (interface)
│   │   └── EnrichmentServiceImpl
│   ├── domain/
│   │   ├── EnrichmentResult         (value object)
│   │   └── EnrichmentStatus         (enum)
│   ├── processor/
│   │   ├── AbstractEnrichmentProcessor (abstract — Template Method)
│   │   ├── WebsiteEnrichmentProcessor
│   │   ├── SocialMediaEnrichmentProcessor
│   │   └── ContactEnrichmentProcessor
│   ├── repository/
│   │   └── EnrichmentResultRepository
│   ├── dto/
│   │   └── EnrichmentResultDto
│   ├── mapper/
│   │   └── EnrichmentMapper
│   └── exception/
│       └── EnrichmentException
│
├── website/
│   ├── controller/
│   │   └── WebsiteAuditController
│   ├── application/
│   │   ├── WebsiteIntelligenceService   (interface)
│   │   └── WebsiteIntelligenceServiceImpl
│   ├── domain/
│   │   ├── WebsiteAudit             (JPA entity)
│   │   ├── WebsiteAuditStatus       (enum)
│   │   ├── PerformanceMetrics       (@Embeddable)
│   │   └── SeoMetrics               (@Embeddable)
│   ├── client/
│   │   ├── WebsiteIntelligenceClient    (interface — Port)
│   │   ├── WebsiteIntelligenceHttpClient (Adapter — calls Node.js)
│   │   ├── AuditRequest             (internal request value object)
│   │   ├── AuditResponse            (internal response value object)
│   │   ├── ScreenshotRequest
│   │   └── ScreenshotResponse
│   ├── event/
│   │   └── AuditCompletedEvent
│   ├── repository/
│   │   └── WebsiteAuditRepository
│   ├── dto/
│   │   ├── WebsiteAuditResponse
│   │   └── AuditIssueSummaryDto
│   ├── mapper/
│   │   └── WebsiteAuditMapper
│   └── exception/
│       └── WebsiteAuditException
│
├── scoring/
│   ├── application/
│   │   ├── OpportunityScoringService    (interface)
│   │   └── OpportunityScoringServiceImpl
│   ├── domain/
│   │   ├── OpportunityScore         (value object)
│   │   ├── ScoreReason              (value object)
│   │   ├── ScoringContext           (value object — input to pipeline)
│   │   └── OpportunityTier          (enum: HOT, WARM, COLD)
│   ├── rule/
│   │   ├── ScoringRule              (interface — Chain of Responsibility)
│   │   ├── WebsiteQualityRule
│   │   ├── BusinessValueRule
│   │   ├── OnlinePresenceRule
│   │   └── ScoringRulePipeline      (executes chain, aggregates score)
│   ├── repository/
│   │   └── OpportunityScoreRepository
│   ├── dto/
│   │   ├── OpportunityScoreResponse
│   │   └── ScoreBreakdownDto
│   ├── mapper/
│   │   └── ScoringMapper
│   └── exception/
│       └── ScoringException
│
├── report/
│   ├── controller/
│   │   └── ReportController
│   ├── application/
│   │   ├── ReportService            (interface)
│   │   └── ReportServiceImpl
│   ├── domain/
│   │   ├── Report                   (JPA entity)
│   │   ├── ReportStatus             (enum)
│   │   └── ReportFormat             (enum: PDF, HTML)
│   ├── generator/
│   │   ├── ReportGenerator          (interface — Strategy)
│   │   ├── PdfReportGenerator
│   │   ├── HtmlReportGenerator
│   │   └── ReportGeneratorFactory
│   ├── builder/
│   │   ├── ReportBuilder            (Builder pattern)
│   │   └── ReportData               (assembled data for generation)
│   ├── event/
│   │   └── ReportGeneratedEvent
│   ├── repository/
│   │   └── ReportRepository
│   ├── dto/
│   │   ├── GenerateReportRequest
│   │   └── ReportResponse
│   ├── mapper/
│   │   └── ReportMapper
│   └── exception/
│       └── ReportGenerationException
│
├── outreach/
│   ├── controller/
│   │   └── OutreachController
│   ├── application/
│   │   ├── OutreachService          (interface)
│   │   └── OutreachServiceImpl
│   ├── domain/
│   │   ├── OutreachMessage          (JPA entity)
│   │   ├── MessageTemplate          (value object)
│   │   ├── OutreachChannel          (enum: EMAIL, WHATSAPP)
│   │   └── OutreachStatus           (enum)
│   ├── generator/
│   │   ├── MessageGenerator         (interface — Strategy)
│   │   ├── EmailMessageGenerator
│   │   ├── WhatsappMessageGenerator
│   │   └── MessageGeneratorFactory
│   ├── repository/
│   │   ├── OutreachMessageRepository
│   │   └── MessageTemplateRepository
│   ├── dto/
│   │   ├── SendOutreachRequest
│   │   └── OutreachMessageResponse
│   ├── mapper/
│   │   └── OutreachMapper
│   └── exception/
│       └── OutreachException
│
├── workflow/
│   ├── campaign/
│   │   ├── CampaignWorkflow         (@WorkflowInterface — Temporal)
│   │   └── CampaignWorkflowImpl     (@WorkflowImpl)
│   ├── activity/
│   │   ├── DiscoveryActivity        (@ActivityInterface)
│   │   ├── DiscoveryActivityImpl    (@ActivityImpl — delegates to DiscoveryService)
│   │   ├── EnrichmentActivity       (@ActivityInterface)
│   │   ├── EnrichmentActivityImpl
│   │   ├── WebsiteAuditActivity     (@ActivityInterface)
│   │   ├── WebsiteAuditActivityImpl
│   │   ├── ScoringActivity          (@ActivityInterface)
│   │   ├── ScoringActivityImpl
│   │   ├── ReportActivity           (@ActivityInterface)
│   │   ├── ReportActivityImpl
│   │   ├── OutreachActivity         (@ActivityInterface)
│   │   └── OutreachActivityImpl
│   ├── command/
│   │   ├── WorkflowCommand          (interface)
│   │   ├── StartCampaignCommand
│   │   ├── AuditBusinessCommand
│   │   ├── GenerateReportCommand
│   │   └── WorkflowCommandDispatcher
│   └── execution/
│       ├── WorkflowExecution        (JPA entity — audit log)
│       └── WorkflowExecutionRepository
│
├── integration/
│   ├── google/
│   │   ├── GooglePlacesClient       (interface)
│   │   ├── GooglePlacesHttpClient   (RestClient impl)
│   │   ├── GooglePlacesAdapter      (converts GooglePlaceResponse → BusinessCandidate)
│   │   └── dto/
│   │       ├── GooglePlacesSearchRequest
│   │       ├── GooglePlaceResponse
│   │       └── GooglePlacesSearchResponse
│   └── osm/
│       ├── OsmClient                (interface)
│       ├── OsmHttpClient
│       ├── OsmAdapter
│       └── dto/
│           ├── OsmSearchRequest
│           └── OsmPlaceResponse
│
├── analytics/
│   ├── controller/
│   │   └── AnalyticsController
│   ├── application/
│   │   ├── AnalyticsService         (interface)
│   │   └── AnalyticsServiceImpl
│   ├── domain/
│   │   ├── CampaignMetrics          (value object)
│   │   └── DashboardStats           (value object)
│   ├── repository/
│   │   └── AnalyticsQueryRepository (custom JPQL/native queries — read-only)
│   ├── dto/
│   │   ├── CampaignMetricsResponse
│   │   └── DashboardStatsResponse
│   └── mapper/
│       └── AnalyticsMapper
│
└── configuration/
    ├── TemporalConfiguration        (worker registration, stubs)
    ├── JpaConfiguration             (auditing, naming)
    ├── WebClientConfiguration       (RestClient beans for Node.js + Google)
    ├── AsyncConfiguration           (@EnableAsync, task executor)
    ├── SecurityConfiguration        (CORS, auth filter)
    ├── FlywayConfiguration
    ├── SwaggerConfiguration
    └── properties/
        ├── AppProperties
        ├── TemporalProperties
        ├── GooglePlacesProperties
        └── WebsiteIntelligenceProperties
```

---

## 3. Module Designs

### 3.1 `common` — Shared Kernel

#### `AuditableEntity` (abstract, @MappedSuperclass)
```
Fields : id (UUID), createdAt (OffsetDateTime), updatedAt (OffsetDateTime)
Lifecycle : @PrePersist sets createdAt/updatedAt; @PreUpdate sets updatedAt
Purpose : All JPA entities extend this. Never duplicate audit fields.
```

#### `ApiResponse<T>`
```
Fields : data (T), message (String), timestamp (OffsetDateTime)
Factory : ApiResponse.ok(T data), ApiResponse.created(T data)
Purpose : Consistent HTTP envelope. Controllers return ResponseEntity<ApiResponse<T>>.
```

#### `PageResponse<T>`
```
Fields : content (List<T>), page, size, totalElements, totalPages
Purpose : Wraps Spring Page into a JSON-stable DTO (not coupled to Spring internals).
```

#### `DomainEvent` (interface)
```
Methods : UUID eventId(), OffsetDateTime occurredAt(), String aggregateId()
Purpose : Marker + metadata for all domain events. Published via DomainEventPublisher.
```

#### `DomainEventPublisher`
```
Dependency : ApplicationEventPublisher (Spring)
Method : publish(DomainEvent event)
Purpose : Decouples domain objects from Spring; easy to swap to Kafka later.
Note : @Async for non-critical events.
```

#### `GlobalExceptionHandler` (@RestControllerAdvice)
```
Handles : ResourceNotFoundException → 404, BusinessRuleViolationException → 422,
          ConflictException → 409, IntegrationException → 502,
          MethodArgumentNotValidException → 400, GrowthRadarException → 500
Returns : ResponseEntity<ErrorResponse> consistently
```

---

### 3.2 `campaign` — Campaign Management

#### `Campaign` (JPA entity, rich domain model)
```
Table    : campaign
Fields   : id, name, description, status (CampaignStatus), criteria (CampaignCriteria @Embedded),
           discoveryProvider (ProviderType), maxBusinesses, discoveredCount,
           auditedCount, scoredCount, workflowId, startedAt, completedAt,
           createdAt, updatedAt
Behaviour:
  start()     — validates DRAFT state, sets status=RUNNING, startedAt=now()
  pause()     — validates RUNNING state, sets status=PAUSED
  resume()    — validates PAUSED state, sets status=RUNNING
  complete()  — validates RUNNING state, sets status=COMPLETED, completedAt=now()
  fail()      — sets status=FAILED from any active state
  incrementDiscovered(int n)  — thread-safe count increment
  incrementAudited()
  incrementScored()
Invariant: State transitions enforced inside the entity; InvalidCampaignStateException thrown on violation
```

#### `CampaignCriteria` (@Embeddable)
```
Fields : keywords (List<String> @ElementCollection), locations (List<String> @ElementCollection),
         radius (Integer — km), minRating (Double), categories (List<String>)
Purpose : Encapsulates all discovery filter parameters. Passed to DiscoveryProvider.
```

#### `CampaignStatus` (enum)
```
Values : DRAFT, RUNNING, PAUSED, COMPLETED, FAILED
Purpose : Controls lifecycle. Campaign entity enforces valid transitions.
```

#### `CampaignService` (interface)
```java
CampaignResponse      createCampaign(CreateCampaignRequest request);
CampaignResponse      getCampaign(UUID id);
Page<CampaignSummaryResponse> listCampaigns(Pageable pageable);
CampaignResponse      updateCampaign(UUID id, UpdateCampaignRequest request);
void                  startCampaign(UUID id);
void                  pauseCampaign(UUID id);
void                  deleteCampaign(UUID id);
```

#### `CampaignServiceImpl`
```
Dependencies : CampaignRepository, WorkflowCommandDispatcher, DomainEventPublisher, CampaignMapper
start()      : loads Campaign, calls campaign.start(), persists, dispatches StartCampaignCommand,
               publishes CampaignStartedEvent
create()     : validates, builds Campaign, persists, publishes CampaignCreatedEvent
```

#### `CampaignController`
```
Routes:
  POST   /api/v1/campaigns              → createCampaign
  GET    /api/v1/campaigns              → listCampaigns (paginated)
  GET    /api/v1/campaigns/{id}         → getCampaign
  PUT    /api/v1/campaigns/{id}         → updateCampaign
  POST   /api/v1/campaigns/{id}/start   → startCampaign
  POST   /api/v1/campaigns/{id}/pause   → pauseCampaign
  DELETE /api/v1/campaigns/{id}         → deleteCampaign
Responsibility : Request validation (@Valid), delegate to CampaignService, wrap in ApiResponse
```

#### `CampaignMapper` (@Mapper)
```
createCampaignRequest → Campaign
campaign              → CampaignResponse
campaign              → CampaignSummaryResponse
```

#### Domain Events
```
CampaignCreatedEvent   : campaignId, name, occurredAt
CampaignStartedEvent   : campaignId, workflowId, occurredAt
CampaignPausedEvent    : campaignId, occurredAt
CampaignCompletedEvent : campaignId, discoveredCount, auditedCount, scoredCount, occurredAt
```

---

### 3.3 `business` — Business Entity Management

#### `Business` (JPA entity)
```
Table    : business
Fields   : id, campaignId, name, category, contactInfo (ContactInfo @Embedded),
           location (Location @Embedded), googlePlaceId, googleRating, reviewCount,
           opportunityScore, opportunityTier, status (BusinessStatus),
           externalId, sourceProvider (ProviderType), createdAt, updatedAt
Behaviour:
  markEnriched()        — status → ENRICHED
  markAudited()         — status → AUDITED
  applyScore(int score) — sets opportunityScore, derives opportunityTier
  markOutreachSent()    — status → OUTREACH_SENT
```

#### `ContactInfo` (@Embeddable)
```
Fields : phone, email, websiteUrl
```

#### `Location` (@Embeddable)
```
Fields : address, city, state, country, postalCode, latitude, longitude
```

#### `BusinessStatus` (enum)
```
Values : DISCOVERED, ENRICHED, AUDITED, SCORED, REPORT_GENERATED, OUTREACH_SENT, SKIPPED
```

#### `BusinessService` (interface)
```java
Business              saveBusiness(Business business);
Business              getById(UUID id);
Page<BusinessSummaryResponse> listByCampaign(UUID campaignId, Pageable pageable);
List<Business>        findUnauditedByCampaign(UUID campaignId);
List<Business>        findUnscoredByCampaign(UUID campaignId);
void                  applyOpportunityScore(UUID businessId, int score, OpportunityTier tier);
```

#### `BusinessRepository`
```java
Page<Business> findByCampaignId(UUID campaignId, Pageable pageable);
List<Business> findByCampaignIdAndStatus(UUID campaignId, BusinessStatus status);
Optional<Business> findByExternalIdAndCampaignId(String externalId, UUID campaignId);
```

---

### 3.4 `discovery` — Business Discovery

#### `DiscoveryProvider` (interface — Strategy Pattern)
```java
DiscoveryResponse discover(DiscoveryRequest request);
boolean           supports(ProviderType type);
```

#### `DiscoveryRequest` (value object)
```
Fields : campaignId (UUID), criteria (CampaignCriteria), providerType (ProviderType), maxResults (int)
```

#### `DiscoveryResponse` (value object)
```
Fields : campaignId, candidates (List<BusinessCandidate>), totalFound (int), providerType, discoveredAt
```

#### `BusinessCandidate` (value object)
```
Fields : externalId, name, category, phone, email, websiteUrl,
         address, city, state, country, latitude, longitude,
         rating, reviewCount, sourceProvider
Purpose : Raw discovered data before it becomes a persisted Business entity.
          Intentionally NOT a JPA entity — keeps discovery layer pure.
```

#### `DiscoveryProviderFactory` (Factory Pattern)
```java
DiscoveryProvider getProvider(ProviderType type);
// Holds Map<ProviderType, DiscoveryProvider> — injected by Spring via List<DiscoveryProvider>
```

#### `GooglePlacesDiscoveryProvider`
```
Implements : DiscoveryProvider
Dependencies : GooglePlacesClient, GooglePlacesAdapter
discover()  : calls GooglePlacesClient.searchNearby(), adapts each GooglePlaceResponse
              to BusinessCandidate via GooglePlacesAdapter, returns DiscoveryResponse
```

#### `OpenStreetMapDiscoveryProvider`
```
Implements : DiscoveryProvider
Dependencies : OsmClient, OsmAdapter
```

#### `CsvDiscoveryProvider`
```
Implements : DiscoveryProvider
Purpose    : Reads from a pre-uploaded CSV file (future batch import flow)
```

#### `MockDiscoveryProvider`
```
Implements : DiscoveryProvider
Purpose    : Returns deterministic fake data for dev/test environments
```

#### `DiscoveryService` (interface)
```java
DiscoveryResponse discover(UUID campaignId);
```

#### `DiscoveryServiceImpl`
```
Dependencies : CampaignService, BusinessService, DiscoveryProviderFactory, DomainEventPublisher
discover()   : loads campaign → builds DiscoveryRequest → gets provider via factory
               → calls provider.discover() → converts candidates to Business entities
               → bulk-saves via BusinessService → publishes BusinessDiscoveredEvent per batch
               → returns DiscoveryResponse
Dedup logic  : checks BusinessRepository.findByExternalIdAndCampaignId() before save
```

---

### 3.5 `enrichment` — Data Enrichment

#### `AbstractEnrichmentProcessor` (abstract — Template Method Pattern)
```java
// Template method — subclasses implement steps
final EnrichmentResult process(Business business) {
    validate(business);         // hook — subclass can override
    EnrichmentResult result = doEnrich(business);  // abstract
    postProcess(business, result);                 // hook
    return result;
}
abstract EnrichmentResult doEnrich(Business business);
void validate(Business business)  { /* default: no-op */ }
void postProcess(Business b, EnrichmentResult r) { /* default: no-op */ }
```

#### `WebsiteEnrichmentProcessor`
```
Extends : AbstractEnrichmentProcessor
doEnrich : fetches HTTP headers, checks SSL, identifies CMS via response signatures
           (no browser — plain HTTP only; browser work is in website module)
```

#### `SocialMediaEnrichmentProcessor`
```
Extends : AbstractEnrichmentProcessor
doEnrich : searches for LinkedIn/Facebook presence using public APIs or scrape hints
```

#### `ContactEnrichmentProcessor`
```
Extends : AbstractEnrichmentProcessor
doEnrich : extracts/validates phone/email from website HTML if missing on Business
```

#### `EnrichmentService` (interface)
```java
void enrichBusiness(UUID businessId);
void enrichAllByCampaign(UUID campaignId);
```

#### `EnrichmentServiceImpl`
```
Dependencies : BusinessService, List<AbstractEnrichmentProcessor>
enrichBusiness : runs each processor in order, aggregates results,
                 calls business.markEnriched(), saves, publishes BusinessEnrichedEvent
```

---

### 3.6 `website` — Website Intelligence

#### `WebsiteIntelligenceClient` (interface — Port)
```java
AuditResponse     auditWebsite(AuditRequest request);
ScreenshotResponse generateScreenshot(ScreenshotRequest request);
```
> **Note:** This is the seam between Java backend and the Node.js browser service.

#### `WebsiteIntelligenceHttpClient` (Adapter)
```
Implements : WebsiteIntelligenceClient
Dependency : RestClient (Spring 6), WebsiteIntelligenceProperties (baseUrl, timeout, apiKey)
auditWebsite : POST {baseUrl}/audit — serialises AuditRequest, deserialises AuditResponse
               throws IntegrationException on 4xx/5xx with circuit-breaker ready wrapper
```

#### `WebsiteAudit` (JPA entity)
```
Table    : website_audit
Fields   : id, businessId, campaignId, websiteUrl, status (WebsiteAuditStatus),
           performance (PerformanceMetrics @Embedded), seo (SeoMetrics @Embedded),
           isMobileFriendly, hasSsl, hasContactForm, hasPhoneNumber, cmsPlatform,
           hasAnalytics, hasChatWidget, rawHtmlSnippet, errorMessage,
           auditedAt, auditDurationMs, createdAt, updatedAt
Behaviour : markCompleted(AuditResponse) — maps response fields, sets status=COMPLETED
            markFailed(String error)     — sets status=FAILED, errorMessage
```

#### `PerformanceMetrics` (@Embeddable)
```
Fields : pageLoadTimeMs, timeToFirstByteMs, performanceScore
```

#### `SeoMetrics` (@Embeddable)
```
Fields : hasMetaTitle, hasMetaDescription, hasH1Tag, seoScore
```

#### `WebsiteIntelligenceService` (interface)
```java
WebsiteAuditResponse auditBusiness(UUID businessId);
WebsiteAuditResponse getAudit(UUID businessId);
List<WebsiteAuditResponse> listAuditsByCampaign(UUID campaignId);
```

#### `WebsiteIntelligenceServiceImpl`
```
Dependencies : BusinessService, WebsiteIntelligenceClient, WebsiteAuditRepository,
               WebsiteAuditMapper, DomainEventPublisher
auditBusiness : loads Business → builds AuditRequest → calls client.auditWebsite()
                → maps response to WebsiteAudit entity → saves → publishes AuditCompletedEvent
                → calls businessService.markAudited()
```

---

### 3.7 `scoring` — Opportunity Scoring

#### `ScoringRule` (interface — Chain of Responsibility)
```java
void apply(ScoringContext context, OpportunityScore.Builder scoreBuilder);
int  order();   // determines position in pipeline
```

#### `ScoringContext` (value object)
```
Fields : business (Business), audit (WebsiteAudit), maxPossibleScore (int)
Purpose : Immutable snapshot passed through all rules. Rules read, never write to it.
```

#### `WebsiteQualityRule`
```
Implements : ScoringRule
order()    : 1
apply()    : awards points for performanceScore, seoScore, SSL, mobile-friendly
             adds ScoreReason entry for each sub-criterion
```

#### `BusinessValueRule`
```
Implements : ScoringRule
order()    : 2
apply()    : awards points for googleRating, reviewCount, business category weight
```

#### `OnlinePresenceRule`
```
Implements : ScoringRule
order()    : 3
apply()    : deducts/awards based on has chat widget, analytics, contact form
```

#### `ScoringRulePipeline`
```
Dependencies : List<ScoringRule> (injected by Spring, sorted by order())
score(ScoringContext) : iterates rules, passes mutable OpportunityScore.Builder,
                        returns final OpportunityScore
```

#### `OpportunityScore` (value object)
```
Fields : businessId, totalScore (int 0-100), tier (OpportunityTier), reasons (List<ScoreReason>)
Builder : fluent builder — addPoints(int, String reason), setTier(OpportunityTier)
```

#### `ScoreReason` (value object)
```
Fields : ruleName, points (int), description
```

#### `OpportunityScoringService` (interface)
```java
OpportunityScore scoreBusinesss(UUID businessId);
void             scoreByCampaign(UUID campaignId);
```

#### `OpportunityScoringServiceImpl`
```
Dependencies : BusinessService, WebsiteAuditRepository, ScoringRulePipeline, DomainEventPublisher
scoreBusinesss : loads Business + WebsiteAudit → builds ScoringContext
                 → pipeline.score() → applies score to Business → persists → event
```

---

### 3.8 `report` — Report Generation

#### `ReportGenerator` (interface — Strategy Pattern)
```java
byte[]    generate(ReportData data);
ReportFormat supportedFormat();
```

#### `ReportData` (assembled via Builder)
```
Fields : business (Business), audit (WebsiteAudit), score (OpportunityScore),
         campaignName, generatedAt, templateConfig (Map<String,Object>)
```

#### `ReportBuilder` (Builder Pattern)
```java
ReportBuilder withBusiness(Business b)
ReportBuilder withAudit(WebsiteAudit a)
ReportBuilder withScore(OpportunityScore s)
ReportBuilder withCampaign(Campaign c)
ReportData    build()
// Validates completeness — throws if required fields missing
```

#### `PdfReportGenerator`
```
Implements : ReportGenerator
generate() : uses iText/Flying Saucer to render HTML template → PDF bytes
             (template loading is infrastructure detail, not business logic)
```

#### `HtmlReportGenerator`
```
Implements : ReportGenerator
generate() : uses Thymeleaf template engine → rendered HTML string as bytes
```

#### `ReportGeneratorFactory`
```
Method : ReportGenerator getGenerator(ReportFormat format)
Holds  : Map<ReportFormat, ReportGenerator> built from Spring-injected list
```

#### `ReportService` (interface)
```java
ReportResponse generateReport(UUID businessId, ReportFormat format);
ReportResponse getReport(UUID reportId);
List<ReportResponse> listByCampaign(UUID campaignId);
```

#### `ReportServiceImpl`
```
Dependencies : BusinessService, WebsiteAuditRepository, OpportunityScoringService,
               ReportBuilder, ReportGeneratorFactory, ReportRepository, ReportMapper,
               DomainEventPublisher
generateReport : assembles ReportData via ReportBuilder → selects generator via factory
                 → generates bytes → stores file → persists Report entity → publishes event
```

---

### 3.9 `outreach` — Outreach Management

#### `MessageGenerator` (interface — Strategy Pattern)
```java
OutreachMessage generate(Business business, MessageTemplate template);
OutreachChannel supportedChannel();
```

#### `MessageTemplate` (value object)
```
Fields : templateId, subjectTemplate, bodyTemplate, variables (Map<String,String>)
Purpose : Stored template with variable placeholders.
```

#### `EmailMessageGenerator`
```
Implements : MessageGenerator
generate() : resolves template variables using business data,
             returns OutreachMessage with subject + HTML body
```

#### `WhatsappMessageGenerator`
```
Implements : MessageGenerator
generate() : produces plain-text WhatsApp message from template
```

#### `MessageGeneratorFactory`
```
Method : MessageGenerator getGenerator(OutreachChannel channel)
```

#### `OutreachMessage` (JPA entity)
```
Table    : outreach
Fields   : id, businessId, campaignId, channel, status, recipientEmail, recipientPhone,
           subject, body, templateId, sentAt, openedAt, repliedAt,
           followUpCount, nextFollowUpAt, createdAt, updatedAt
Behaviour:
  markSent()         — status=SENT, sentAt=now()
  markOpened()       — openedAt=now()
  markReplied()      — repliedAt=now()
  scheduleFollowUp() — increments followUpCount, sets nextFollowUpAt
```

#### `OutreachService` (interface)
```java
OutreachMessageResponse sendOutreach(UUID businessId, SendOutreachRequest request);
OutreachMessageResponse getOutreach(UUID outreachId);
List<OutreachMessageResponse> listByCampaign(UUID campaignId);
void                    markOpened(UUID outreachId);
void                    markReplied(UUID outreachId);
```

---

### 3.10 `workflow` — Temporal Orchestration

#### `CampaignWorkflow` (@WorkflowInterface)
```java
@WorkflowInterface
public interface CampaignWorkflow {
    @WorkflowMethod
    void execute(UUID campaignId);

    @SignalMethod
    void pause();

    @SignalMethod
    void resume();

    @QueryMethod
    String getStatus();
}
```

#### `CampaignWorkflowImpl` (@WorkflowImpl)
```
Step 1 : DiscoveryActivity.runDiscovery(campaignId)
Step 2 : for each discovered business batch:
           EnrichmentActivity.enrichBusiness(businessId)
           WebsiteAuditActivity.auditWebsite(businessId)
           ScoringActivity.scoreBusiness(businessId)
           ReportActivity.generateReport(businessId)
           OutreachActivity.sendOutreach(businessId)
Step 3 : mark campaign COMPLETED

Pause handling : Workflow.await(() -> !paused) — blocks Temporal thread, not JVM thread
Error handling : activity retries configured per activity type;
                 single business failure is isolated — workflow continues for others
```

#### Activity Interfaces
```java
@ActivityInterface
public interface DiscoveryActivity {
    int runDiscovery(UUID campaignId);  // returns count
}

@ActivityInterface
public interface EnrichmentActivity {
    void enrichBusiness(UUID businessId);
}

@ActivityInterface
public interface WebsiteAuditActivity {
    void auditWebsite(UUID businessId);
}

@ActivityInterface
public interface ScoringActivity {
    void scoreBusiness(UUID businessId);
}

@ActivityInterface
public interface ReportActivity {
    void generateReport(UUID businessId);
}

@ActivityInterface
public interface OutreachActivity {
    void sendOutreach(UUID businessId);
}
```

#### Activity Implementations
```
Each ActivityImpl is a thin delegate:
  - @Component
  - Injects the corresponding domain service
  - No business logic — only calls the service method

DiscoveryActivityImpl   → DiscoveryService.discover(campaignId)
EnrichmentActivityImpl  → EnrichmentService.enrichBusiness(businessId)
WebsiteAuditActivityImpl→ WebsiteIntelligenceService.auditBusiness(businessId)
ScoringActivityImpl     → OpportunityScoringService.scoreBusiness(businessId)
ReportActivityImpl      → ReportService.generateReport(businessId, PDF)
OutreachActivityImpl    → OutreachService.sendOutreach(businessId, ...)
```

#### Command Pattern — `workflow/command`
```
WorkflowCommand (interface):
  void execute()

StartCampaignCommand:
  Fields : campaignId (UUID), workflowClient (WorkflowClient), properties (TemporalProperties)
  execute() : builds CampaignWorkflowStub → starts async → returns workflowId

AuditBusinessCommand:
  Fields : businessId (UUID)
  execute() : triggers standalone audit for a single business (ad-hoc use)

GenerateReportCommand:
  Fields : businessId (UUID), format (ReportFormat)
  execute() : triggers report generation directly

WorkflowCommandDispatcher:
  dispatch(WorkflowCommand command) : executes the command
  Purpose : Separates command creation from execution; enables future queuing
```

#### `WorkflowExecution` (JPA entity — audit log)
```
Table  : workflow_execution
Fields : id, workflowId, workflowType, campaignId, status, startedAt,
         completedAt, errorMessage, createdAt, updatedAt
Purpose: Local record of Temporal workflow lifecycle for querying without hitting Temporal server
```

---

### 3.11 `integration` — External Adapters

#### Google Places

| Class | Responsibility |
|-------|---------------|
| `GooglePlacesClient` (interface) | Port — declares what the Google Places integration can do |
| `GooglePlacesHttpClient` | Adapter — calls Google Places API via RestClient; handles auth, rate limits |
| `GooglePlacesAdapter` | Converts `GooglePlaceResponse` → `BusinessCandidate`; isolates Google's schema from domain |
| `GooglePlacesSearchRequest` | Request DTO for the HTTP call |
| `GooglePlaceResponse` | Raw Google API response DTO |
| `GooglePlacesSearchResponse` | Wraps list of results + next page token |

#### OpenStreetMap (Nominatim / Overpass)

| Class | Responsibility |
|-------|---------------|
| `OsmClient` (interface) | Port |
| `OsmHttpClient` | Adapter — calls OSM Overpass API |
| `OsmAdapter` | Converts OSM element → `BusinessCandidate` |

---

### 3.12 `analytics` — Dashboard & Metrics

#### `AnalyticsService` (interface)
```java
DashboardStatsResponse    getDashboardStats();
CampaignMetricsResponse   getCampaignMetrics(UUID campaignId);
```

#### `AnalyticsQueryRepository`
```
Custom repository using @Query (JPQL/native) — read-only projections.
No CUD operations. Queries aggregated counts from campaign, business, website_audit, report tables.
Keeps analytical queries isolated from domain repositories.
```

#### `CampaignMetrics` (value object)
```
Fields : campaignId, totalDiscovered, totalAudited, totalScored, totalReported,
         avgOpportunityScore, hotCount, warmCount, coldCount
```

---

### 3.13 `configuration`

| Class | Responsibility |
|-------|---------------|
| `TemporalConfiguration` | Creates WorkflowClient, WorkflowServiceStubs; registers workers with all Activities |
| `JpaConfiguration` | Enables JPA auditing (@EnableJpaAuditing), configures naming strategy |
| `WebClientConfiguration` | Declares RestClient beans for Node.js service and Google Places |
| `AsyncConfiguration` | @EnableAsync, defines ThreadPoolTaskExecutor for @Async methods |
| `SecurityConfiguration` | CORS policy, API key or JWT filter placeholder |
| `SwaggerConfiguration` | OpenAPI info, security scheme |
| `AppProperties` | Top-level @ConfigurationProperties: app.name, app.version |
| `GooglePlacesProperties` | google.places.api-key, base-url, timeout |
| `WebsiteIntelligenceProperties` | website-intelligence.base-url, api-key, timeout-seconds |
| `TemporalProperties` | temporal.host, task-queue, namespace |

---

## 4. Design Patterns Reference

### 4.1 Strategy Pattern

| Context | Interface | Implementations |
|---------|-----------|-----------------|
| Discovery provider selection | `DiscoveryProvider` | `GooglePlacesDiscoveryProvider`, `OpenStreetMapDiscoveryProvider`, `CsvDiscoveryProvider`, `MockDiscoveryProvider` |
| Report format | `ReportGenerator` | `PdfReportGenerator`, `HtmlReportGenerator` |
| Outreach channel | `MessageGenerator` | `EmailMessageGenerator`, `WhatsappMessageGenerator` |

All factories (`DiscoveryProviderFactory`, `ReportGeneratorFactory`, `MessageGeneratorFactory`) accept a discriminator and return the correct strategy — new providers/formats require zero changes to existing code (Open/Closed).

---

### 4.2 Factory Pattern

| Factory | Input | Output |
|---------|-------|--------|
| `DiscoveryProviderFactory` | `ProviderType` | `DiscoveryProvider` |
| `ReportGeneratorFactory` | `ReportFormat` | `ReportGenerator` |
| `MessageGeneratorFactory` | `OutreachChannel` | `MessageGenerator` |

Implementation pattern — inject `List<T>` from Spring, build map on `@PostConstruct`:
```java
@PostConstruct
void init() {
    providers = providerList.stream()
        .collect(toMap(DiscoveryProvider::supportedType, identity()));
}
```

---

### 4.3 Adapter Pattern

| Adapter | Converts From | Converts To |
|---------|--------------|-------------|
| `GooglePlacesAdapter` | `GooglePlaceResponse` | `BusinessCandidate` |
| `OsmAdapter` | `OsmPlaceResponse` | `BusinessCandidate` |
| `WebsiteIntelligenceHttpClient` | HTTP JSON response | `AuditResponse` |

External DTOs never leak beyond the `integration` or `client` package.

---

### 4.4 Builder Pattern

| Builder | Builds | Why |
|---------|--------|-----|
| `ReportBuilder` | `ReportData` | Multiple optional sources; validates completeness before build |
| `OpportunityScore.Builder` | `OpportunityScore` | Accumulates points + reasons across multiple rules |

---

### 4.5 Template Method Pattern

`AbstractEnrichmentProcessor` defines the enrichment skeleton:

```
process(Business)
  ├── validate(business)         [hook — default: no-op]
  ├── doEnrich(business)         [abstract — subclass required]
  └── postProcess(b, result)     [hook — default: no-op]
```

Adding new enrichment source = extend `AbstractEnrichmentProcessor`, implement `doEnrich()`, register as `@Component`.

---

### 4.6 Observer / Event-Driven

All events implement `DomainEvent`. Published via `DomainEventPublisher` (wraps Spring `ApplicationEventPublisher`).

| Event | Trigger | Listener (future) |
|-------|---------|-----------|
| `CampaignCreatedEvent` | Campaign.create() | Analytics update |
| `CampaignStartedEvent` | Campaign.start() | WorkflowExecution log |
| `BusinessDiscoveredEvent` | DiscoveryService | Campaign counter update |
| `BusinessEnrichedEvent` | EnrichmentService | Analytics |
| `AuditCompletedEvent` | WebsiteIntelligenceService | Campaign audit counter |
| `ReportGeneratedEvent` | ReportService | Notification trigger |

Events are currently synchronous Spring events. To migrate to Kafka: replace `DomainEventPublisher` implementation — no domain code changes required.

---

### 4.7 Command Pattern

| Command | Executor | Side Effect |
|---------|---------|------------|
| `StartCampaignCommand` | `WorkflowCommandDispatcher` | Starts Temporal CampaignWorkflow |
| `AuditBusinessCommand` | `WorkflowCommandDispatcher` | Triggers single-business audit |
| `GenerateReportCommand` | `WorkflowCommandDispatcher` | Triggers report generation |

Commands encapsulate all parameters needed for execution. Dispatcher is the single entry point to Temporal.

---

### 4.8 Chain of Responsibility

`ScoringRulePipeline` passes `ScoringContext` through `List<ScoringRule>` ordered by `order()`.

Each rule:
- Reads `ScoringContext` (immutable)
- Appends to `OpportunityScore.Builder` (mutable accumulator)
- Does NOT decide whether to stop the chain (all rules always run for auditability)

Adding new scoring signal = implement `ScoringRule`, annotate `@Component`, set `order()`.

---

## 5. Dependency Flow Rules

```
HTTP Layer         : CampaignController
                          ↓
Application Layer  : CampaignServiceImpl
                          ↓
Domain Layer       : Campaign (entity), CampaignCriteria (VO)
                          ↓
Persistence Layer  : CampaignRepository (JPA)
```

### Module dependency rules

```
campaign      → workflow (dispatches commands)
campaign      → common (events, exceptions)

discovery     → campaign (reads criteria)
discovery     → business (saves candidates)
discovery     → integration (Google, OSM)

enrichment    → business (reads/updates)

website       → business (reads/updates)
website       → integration/client (Node.js via WebsiteIntelligenceClient)

scoring       → business (reads/updates)
scoring       → website (reads audit)

report        → business, website, scoring (reads all)

outreach      → business, report (reads)

workflow      → ALL domain services (via activity impls)

analytics     → campaign, business, website, report (read-only queries)
```

### Forbidden cross-module dependencies

```
NEVER: scoring → discovery
NEVER: report → workflow (report does not know about Temporal)
NEVER: any module → configuration (configuration depends on all; reverse is wrong)
NEVER: integration → any domain module (integration is a leaf)
```

---

## 6. UML Diagrams

### 6.1 Module Dependency Diagram

```mermaid
graph TD
    CONFIG[configuration]
    COMMON[common]
    INTG[integration]
    CAMP[campaign]
    BIZ[business]
    DISC[discovery]
    ENRICH[enrichment]
    WEB[website]
    SCORE[scoring]
    REPORT[report]
    OUT[outreach]
    WF[workflow]
    ANALYTICS[analytics]

    CONFIG --> COMMON
    CONFIG --> WF

    CAMP --> COMMON
    CAMP --> WF

    DISC --> CAMP
    DISC --> BIZ
    DISC --> INTG
    DISC --> COMMON

    ENRICH --> BIZ
    ENRICH --> COMMON

    WEB --> BIZ
    WEB --> INTG
    WEB --> COMMON

    SCORE --> BIZ
    SCORE --> WEB
    SCORE --> COMMON

    REPORT --> BIZ
    REPORT --> WEB
    REPORT --> SCORE
    REPORT --> CAMP
    REPORT --> COMMON

    OUT --> BIZ
    OUT --> REPORT
    OUT --> COMMON

    WF --> DISC
    WF --> ENRICH
    WF --> WEB
    WF --> SCORE
    WF --> REPORT
    WF --> OUT

    ANALYTICS --> CAMP
    ANALYTICS --> BIZ
    ANALYTICS --> WEB
    ANALYTICS --> REPORT
```

---

### 6.2 Class Relationship — Campaign Module

```mermaid
classDiagram
    class Campaign {
        +UUID id
        +String name
        +CampaignStatus status
        +CampaignCriteria criteria
        +ProviderType discoveryProvider
        +int maxBusinesses
        +int discoveredCount
        +String workflowId
        +start()
        +pause()
        +resume()
        +complete()
        +fail()
        +incrementDiscovered(int)
    }

    class CampaignCriteria {
        +List~String~ keywords
        +List~String~ locations
        +Integer radius
        +Double minRating
    }

    class CampaignStatus {
        <<enumeration>>
        DRAFT
        RUNNING
        PAUSED
        COMPLETED
        FAILED
    }

    class CampaignService {
        <<interface>>
        +createCampaign(CreateCampaignRequest) CampaignResponse
        +getCampaign(UUID) CampaignResponse
        +startCampaign(UUID)
        +pauseCampaign(UUID)
    }

    class CampaignServiceImpl {
        -CampaignRepository repo
        -WorkflowCommandDispatcher dispatcher
        -DomainEventPublisher events
        -CampaignMapper mapper
    }

    class CampaignController {
        -CampaignService service
        +POST /campaigns
        +GET /campaigns
        +POST /campaigns/id/start
    }

    class CampaignRepository {
        <<interface>>
        +findByStatus(CampaignStatus) List
    }

    class CampaignMapper {
        <<interface>>
        +toResponse(Campaign) CampaignResponse
        +toEntity(CreateCampaignRequest) Campaign
    }

    CampaignServiceImpl ..|> CampaignService
    CampaignServiceImpl --> CampaignRepository
    CampaignServiceImpl --> CampaignMapper
    CampaignController --> CampaignService
    Campaign --> CampaignStatus
    Campaign *-- CampaignCriteria
```

---

### 6.3 Class Relationship — Discovery Module

```mermaid
classDiagram
    class DiscoveryProvider {
        <<interface>>
        +discover(DiscoveryRequest) DiscoveryResponse
        +supports(ProviderType) boolean
    }

    class GooglePlacesDiscoveryProvider {
        -GooglePlacesClient client
        -GooglePlacesAdapter adapter
        +discover(DiscoveryRequest) DiscoveryResponse
    }

    class OpenStreetMapDiscoveryProvider {
        -OsmClient client
        -OsmAdapter adapter
    }

    class CsvDiscoveryProvider

    class MockDiscoveryProvider

    class DiscoveryProviderFactory {
        -Map~ProviderType, DiscoveryProvider~ providers
        +getProvider(ProviderType) DiscoveryProvider
    }

    class DiscoveryService {
        <<interface>>
        +discover(UUID campaignId) DiscoveryResponse
    }

    class DiscoveryServiceImpl {
        -CampaignService campaignService
        -BusinessService businessService
        -DiscoveryProviderFactory factory
        -DomainEventPublisher events
    }

    class GooglePlacesAdapter {
        +toBusinessCandidate(GooglePlaceResponse) BusinessCandidate
    }

    class BusinessCandidate {
        +String externalId
        +String name
        +String websiteUrl
        +double latitude
        +double longitude
        +ProviderType sourceProvider
    }

    GooglePlacesDiscoveryProvider ..|> DiscoveryProvider
    OpenStreetMapDiscoveryProvider ..|> DiscoveryProvider
    CsvDiscoveryProvider ..|> DiscoveryProvider
    MockDiscoveryProvider ..|> DiscoveryProvider
    DiscoveryProviderFactory --> DiscoveryProvider
    DiscoveryServiceImpl ..|> DiscoveryService
    DiscoveryServiceImpl --> DiscoveryProviderFactory
    GooglePlacesDiscoveryProvider --> GooglePlacesAdapter
    GooglePlacesAdapter ..> BusinessCandidate
```

---

### 6.4 Class Relationship — Scoring Module

```mermaid
classDiagram
    class ScoringRule {
        <<interface>>
        +apply(ScoringContext, Builder)
        +order() int
    }

    class WebsiteQualityRule {
        +order() int = 1
        +apply(ScoringContext, Builder)
    }

    class BusinessValueRule {
        +order() int = 2
        +apply(ScoringContext, Builder)
    }

    class OnlinePresenceRule {
        +order() int = 3
        +apply(ScoringContext, Builder)
    }

    class ScoringRulePipeline {
        -List~ScoringRule~ rules
        +score(ScoringContext) OpportunityScore
    }

    class ScoringContext {
        +Business business
        +WebsiteAudit audit
        +int maxPossibleScore
    }

    class OpportunityScore {
        +UUID businessId
        +int totalScore
        +OpportunityTier tier
        +List~ScoreReason~ reasons
    }

    class OpportunityTier {
        <<enumeration>>
        HOT
        WARM
        COLD
    }

    class OpportunityScoringServiceImpl {
        -BusinessService businessService
        -WebsiteAuditRepository auditRepo
        -ScoringRulePipeline pipeline
        -DomainEventPublisher events
    }

    WebsiteQualityRule ..|> ScoringRule
    BusinessValueRule ..|> ScoringRule
    OnlinePresenceRule ..|> ScoringRule
    ScoringRulePipeline --> ScoringRule
    ScoringRulePipeline ..> OpportunityScore
    OpportunityScoringServiceImpl --> ScoringRulePipeline
    OpportunityScoringServiceImpl --> ScoringContext
    OpportunityScore --> OpportunityTier
```

---

### 6.5 Sequence — Create Campaign & Start Workflow

```mermaid
sequenceDiagram
    actor User
    participant CC as CampaignController
    participant CS as CampaignServiceImpl
    participant CR as CampaignRepository
    participant DEP as DomainEventPublisher
    participant WCD as WorkflowCommandDispatcher
    participant TC as TemporalClient

    User->>CC: POST /api/v1/campaigns
    CC->>CC: @Valid CreateCampaignRequest
    CC->>CS: createCampaign(request)
    CS->>CS: map request → Campaign entity
    CS->>CR: save(campaign)
    CR-->>CS: Campaign (persisted, id assigned)
    CS->>DEP: publish(CampaignCreatedEvent)
    CS-->>CC: CampaignResponse

    User->>CC: POST /api/v1/campaigns/{id}/start
    CC->>CS: startCampaign(id)
    CS->>CR: findById(id)
    CR-->>CS: Campaign
    CS->>CS: campaign.start()  [validates DRAFT state]
    CS->>CR: save(campaign)  [status=RUNNING]
    CS->>WCD: dispatch(StartCampaignCommand)
    WCD->>TC: newWorkflowStub(CampaignWorkflow)
    TC-->>WCD: workflowId
    WCD-->>CS: workflowId
    CS->>CR: save(campaign with workflowId)
    CS->>DEP: publish(CampaignStartedEvent)
    CS-->>CC: void (204)
    CC-->>User: 204 No Content
```

---

### 6.6 Sequence — Campaign Workflow (Temporal)

```mermaid
sequenceDiagram
    participant CWI as CampaignWorkflowImpl
    participant DA as DiscoveryActivityImpl
    participant DS as DiscoveryService
    participant EA as EnrichmentActivityImpl
    participant ES as EnrichmentService
    participant WA as WebsiteAuditActivityImpl
    participant WIS as WebsiteIntelligenceService
    participant SA as ScoringActivityImpl
    participant SS as OpportunityScoringService
    participant RA as ReportActivityImpl
    participant RS as ReportService
    participant OA as OutreachActivityImpl
    participant OS as OutreachService

    CWI->>DA: runDiscovery(campaignId)
    DA->>DS: discover(campaignId)
    DS-->>DA: businessCount (N)
    DA-->>CWI: N

    loop for each business (parallel batches)
        CWI->>EA: enrichBusiness(businessId)
        EA->>ES: enrichBusiness(businessId)
        ES-->>EA: done

        CWI->>WA: auditWebsite(businessId)
        WA->>WIS: auditBusiness(businessId)
        WIS-->>WA: done

        CWI->>SA: scoreBusiness(businessId)
        SA->>SS: scoreBusiness(businessId)
        SS-->>SA: done

        CWI->>RA: generateReport(businessId)
        RA->>RS: generateReport(businessId, PDF)
        RS-->>RA: done

        CWI->>OA: sendOutreach(businessId)
        OA->>OS: sendOutreach(businessId, ...)
        OS-->>OA: done
    end

    CWI->>CWI: campaign.complete()
```

---

### 6.7 Sequence — Website Audit (Node.js Integration)

```mermaid
sequenceDiagram
    participant WA as WebsiteAuditActivityImpl
    participant WIS as WebsiteIntelligenceServiceImpl
    participant BS as BusinessService
    participant WIC as WebsiteIntelligenceHttpClient
    participant NODE as Node.js Browser Service
    participant WAR as WebsiteAuditRepository
    participant DEP as DomainEventPublisher

    WA->>WIS: auditBusiness(businessId)
    WIS->>BS: getById(businessId)
    BS-->>WIS: Business
    WIS->>WIS: build AuditRequest(url=business.websiteUrl)
    WIS->>WIC: auditWebsite(AuditRequest)
    WIC->>NODE: POST /audit {url, options}
    NODE-->>WIC: 200 AuditResponse JSON
    WIC-->>WIS: AuditResponse

    WIS->>WIS: map AuditResponse → WebsiteAudit entity
    WIS->>WIS: audit.markCompleted(response)
    WIS->>WAR: save(audit)
    WIS->>BS: markAudited(businessId)
    WIS->>DEP: publish(AuditCompletedEvent)
    WIS-->>WA: WebsiteAuditResponse
```

---

## 7. Database → Domain Mapping

| Table | Domain Entity | Module | Notes |
|-------|--------------|--------|-------|
| `campaign` | `Campaign` | campaign | `criteria` columns → `CampaignCriteria` @Embeddable |
| `campaign_keywords` | (element collection on `CampaignCriteria`) | campaign | |
| `campaign_locations` | (element collection on `CampaignCriteria`) | campaign | |
| `business` | `Business` | business | `phone/email/website` → `ContactInfo` @Embeddable; `address/city/...` → `Location` @Embeddable |
| `website_audit` | `WebsiteAudit` | website | `page_load_time_ms/ttfb` → `PerformanceMetrics`; `has_meta_*/seo_score` → `SeoMetrics` |
| `report` | `Report` | report | |
| `outreach` | `OutreachMessage` | outreach | |
| `workflow_execution` | `WorkflowExecution` | workflow/execution | Local audit log — not Temporal's internal state |

---

## 8. API Surface

### Campaign
```
POST   /api/v1/campaigns                    → 201 CampaignResponse
GET    /api/v1/campaigns                    → 200 PageResponse<CampaignSummaryResponse>
GET    /api/v1/campaigns/{id}               → 200 CampaignResponse
PUT    /api/v1/campaigns/{id}               → 200 CampaignResponse
DELETE /api/v1/campaigns/{id}               → 204
POST   /api/v1/campaigns/{id}/start         → 204
POST   /api/v1/campaigns/{id}/pause         → 204
```

### Business
```
GET    /api/v1/campaigns/{cid}/businesses           → 200 PageResponse<BusinessSummaryResponse>
GET    /api/v1/businesses/{id}                      → 200 BusinessResponse
```

### Website Audit
```
POST   /api/v1/businesses/{id}/audit                → 202 WebsiteAuditResponse
GET    /api/v1/businesses/{id}/audit                → 200 WebsiteAuditResponse
GET    /api/v1/campaigns/{cid}/audits               → 200 List<WebsiteAuditResponse>
```

### Scoring
```
GET    /api/v1/businesses/{id}/score                → 200 OpportunityScoreResponse
GET    /api/v1/campaigns/{cid}/scores               → 200 PageResponse<OpportunityScoreResponse>
```

### Report
```
POST   /api/v1/businesses/{id}/reports              → 202 ReportResponse
GET    /api/v1/reports/{id}                         → 200 ReportResponse
GET    /api/v1/campaigns/{cid}/reports              → 200 List<ReportResponse>
GET    /api/v1/reports/{id}/download                → 200 application/pdf
```

### Outreach
```
POST   /api/v1/businesses/{id}/outreach             → 201 OutreachMessageResponse
GET    /api/v1/campaigns/{cid}/outreach             → 200 List<OutreachMessageResponse>
POST   /api/v1/outreach/{id}/opened                 → 204
POST   /api/v1/outreach/{id}/replied                → 204
```

### Analytics
```
GET    /api/v1/analytics/dashboard                  → 200 DashboardStatsResponse
GET    /api/v1/analytics/campaigns/{id}             → 200 CampaignMetricsResponse
```

---

## Implementation Notes for Engineers

1. **Start with `common`** — `AuditableEntity`, `ApiResponse`, `GlobalExceptionHandler`, `DomainEventPublisher` must exist before any feature module.

2. **Campaign → Business → Discovery** — implement in this order; each depends on the previous.

3. **Temporal registration** — all Activity implementations must be registered in `TemporalConfiguration` worker before the workflow can run.

4. **Provider factories** — use `@PostConstruct` + Spring-injected `List<DiscoveryProvider>` to build the map; never use `if-else` chains.

5. **`WebsiteIntelligenceHttpClient`** — inject a named `RestClient` bean from `WebClientConfiguration`. Timeout from `WebsiteIntelligenceProperties`. Wrap 4xx/5xx in `IntegrationException`.

6. **No `@Transactional` in controllers or activities** — transaction boundary is the service method.

7. **Enrichment processors** — collect all `AbstractEnrichmentProcessor` beans via `List<AbstractEnrichmentProcessor>` injection; `EnrichmentServiceImpl` iterates them.

8. **`ScoringRulePipeline`** — sort injected `List<ScoringRule>` by `order()` in constructor; keep list immutable.

9. **Events are `@Async`** — listeners annotated with `@EventListener` + `@Async` to avoid blocking the main transaction thread.

10. **`DiscoverySessionRepository`** — tracks per-campaign discovery runs (providerType, count, timestamp) for observability; not critical-path.
