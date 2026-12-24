# Business Advisory Backend (Spring Boot + PostgreSQL/PostGIS)

Modular monolithic Spring Boot backend for the **AI-Powered Business Opportunity Discovery and Decision Support System**.

## Tech Stack
- **Java 21** (runs cleanly on JDK 23)
- **Spring Boot `4.2.1-SNAPSHOT`** (`webmvc`, `data-jpa`, `validation`, `devtools`)
- **Maven Wrapper** (`mvnw.cmd`)
- **PostgreSQL 19 + PostGIS 3.7** (SRID `4326`)

> **OpenAPI/Swagger note:** `springdoc-openapi` is intentionally not added to `pom.xml` yet because this project currently uses the pre-release `4.2.1-SNAPSHOT` parent. Add it once pinned to a compatible GA release.

## Package Structure
```text
backend/src/main/java/backend/
├── ai/          # Pluggable NLP sentiment & LLM recommendation interfaces + fallbacks
├── config/      # CORS, location-scoring weights, NLP and AI properties
├── controller/  # REST controllers for all 8 modules
├── dto/         # Request/response records + ApiResponse envelope
├── entity/      # Read-only JPA mappings (restaurants, educational_institutions)
├── exception/   # Centralized @RestControllerAdvice error handling
├── repository/  # JPA repositories + native PostGIS JdbcClient repositories
└── service/     # Business logic & orchestration
```

## Existing Database Notes (Read-Only Schema Validation)
`spring.jpa.hibernate.ddl-auto=validate` is enabled so Hibernate verifies mappings without altering or deleting existing tables.

| Table | Rows | Key Notes |
|---|---:|---|
| `public.restaurants` | 231 | `business_id` PK; 200 rows have `rating`; **only 6 rows** directly have `latitude`/`longitude`; `city` is `"Visakhapatnam"`; `average_price` is free text (e.g., `"100 for one"`). |
| `public.restaurant_coordinates` | 205 | No PK; queried via native SQL (`JdbcClient`) for spatial radius competitor analysis. |
| `public.educational_institutions` | 194 | `institution_id` PK; no `area_name` column (area filtering uses PostGIS `ST_Covers`). Rows are not guaranteed to be unique campuses. |
| `public.area_boundaries` | 2 | `MULTIPOLYGON` (SRID `4326`) for `Kommadi` and `Madhurawada`. |
| `public.candidate_locations` | 434 | `POINT` (SRID `4326`) candidate grid points. |
| `public.location_analysis` | 434 | Precomputed nearby counts (`500m`, `1km`, `2km`). **No `suitability_score` column or custom view exists in DB.** |
| `public.restaurants_maps` | 24 | Additional OSM metadata table (not required for current endpoints). |

No customer review table exists yet in `public`.

## Configuration & Running Locally (PowerShell)
Copy variable names from [`.env.example`](.env.example). Never commit secrets.

```powershell
cd D:\books\abcd\business-advisory\backend
$env:DB_URL = "jdbc:postgresql://localhost:5432/business_advisor_db"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "<your-local-password>"
.\mvnw.cmd spring-boot:run
```

Adjust preliminary suitability score weights in `src/main/resources/application.properties` under `app.location-scoring.*` if you want to match a custom formula.

## REST API Reference

All endpoints return a consistent JSON envelope:
```json
{
  "success": true,
  "data": { ... },
  "meta": { ... },
  "timestamp": "2026-12-23T..."
}
```
Errors return `success: false` with a safe `message` (no SQL or credentials exposed).

| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/api/restaurants` | List restaurants (`?area=`, `?foodType=`, `?search=`). |
| `GET` | `/api/institutions` | List educational institutions (`?area=`, `?type=school\|college\|university`). |
| `GET` | `/api/competitors?latitude={lat}&longitude={lon}` | PostGIS nearby competitor counts (`500m`, `1km`, `2km`), ratings, free-text price summary, food-type distribution, density label (optional `?radiusMeters=`, `100..10000`). |
| `GET` | `/api/locations/recommend?area={Kommadi\|Madhurawada}` | Top ranked candidate locations (optional `?limit=`, default `10`, max `50`) using `location_analysis` counts and preliminary heuristic scoring. |
| `GET` | `/api/locations/map` | Candidate points + `areaBoundaries` GeoJSON (`ST_AsGeoJSON`) for Leaflet (optional `?area=`). |
| `POST` | `/api/finance/calculate` | Revenue, fixed/variable expenses, profit, break-even, payback months, ROI %, separating user-provided vs assumed values. |
| `POST` | `/api/risk/assess` | Transparent rule-based assessment across 5 risk categories with explanations and mitigations. |
| `POST` | `/api/reviews/analyze` | Sentiment classification, complaint/preference themes, and keywords. Uses `NLP_SERVICE_URL` when configured, otherwise a labeled lexicon baseline; returns `reviewDataAvailable: false` when empty. |
| `POST` | `/api/market-gaps/analyze` | Combines nearby competitors, wider dataset food-type comparison, and submitted reviews. All findings are flagged `POTENTIAL_OPPORTUNITY`. |
| `POST` | `/api/business/analyze` | Central decision-support endpoint combining Modules 2–7 with grounded summary narration (uses configured LLM API or deterministic fallback). |

## Important Methodological Disclaimers
- **Suitability score (`PRELIMINARY_HEURISTIC`):** Calculated transparently from existing PostGIS counts in `public.location_analysis`. It is **not** a validated prediction of business success.
- **Reviews & Sentiment:** No customer review data is invented. Without `NLP_SERVICE_URL`, sentiment uses a transparent keyword/lexicon baseline (`LEXICON_BASELINE_NO_PRETRAINED_MODEL`).
- **Market gaps:** Categories absent within 2km are labeled `POTENTIAL_OPPORTUNITY` (`DATASET_COMPARISON_NOT_PROVEN_DEMAND`) and require local validation.
- **Risk assessment:** Uses transparent rule-based thresholds (`RULE_BASED_HEURISTIC`), not a trained ML model.
- **Financials:** Assumed defaults (`operatingDaysPerMonth=30`, `variableCostPerCustomer=0.00` when omitted) are explicitly separated from user-provided values.

## Testing

### Unit & Controller Slice Tests (no DB required)
```powershell
cd D:\books\abcd\business-advisory\backend
.\mvnw.cmd -o test "-Dtest=!BackendApplicationTests"
```

### Full Integration Test (verifies live PostgreSQL connection & `ddl-auto=validate`)
```powershell
cd D:\books\abcd\business-advisory\backend
$env:DB_URL = "jdbc:postgresql://localhost:5432/business_advisor_db"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "<your-local-password>"
.\mvnw.cmd -o test
```

### End-to-End Smoke Test (with server running on `:8080`)
```powershell
(Invoke-RestMethod "http://localhost:8080/api/restaurants").meta
(Invoke-RestMethod "http://localhost:8080/api/restaurants?area=Madhurawada").meta
(Invoke-RestMethod "http://localhost:8080/api/institutions?area=Kommadi").meta
(Invoke-RestMethod "http://localhost:8080/api/competitors?latitude=17.8120&longitude=83.3560").data.densityLevel
(Invoke-RestMethod "http://localhost:8080/api/locations/recommend?area=Kommadi").data | Select-Object rank, candidateId, suitabilityScore
(Invoke-RestMethod "http://localhost:8080/api/locations/map?area=Kommadi").meta

$body = @{
  businessType = "Cafe"
  area = "Kommadi"
  financials = @{
    businessType = "Cafe"
    initialInvestment = 500000
    expectedSellingPrice = 150
    estimatedDailyCustomers = 40
    monthlyRent = 30000
    employeeExpenses = 40000
    otherOperatingExpenses = 20000
  }
  reviews = @()
  topLocationsLimit = 5
} | ConvertTo-Json -Depth 5

(Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/business/analyze" -ContentType "application/json" -Body $body).data.recommendation
```
