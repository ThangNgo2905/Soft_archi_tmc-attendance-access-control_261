# Architecture Overview

QR code-based **Attendance and Access Control (AAC)** system for TMC Manufacturing Joint Stock Company (factories: Binh Duong ~800 employees, Long An ~600 employees).

## Tech stack

| Layer | Technology |
|-------|------------|
| Backend | Java 17, Spring Boot 4, Modular Monolith (Clean Architecture / Ports & Adapters), JPA, PostgreSQL, Flyway |
| Frontend | TypeScript, React, Vite, MUI |
| Infra | Docker Compose, Redis (reserved) |
| External | HR/Payroll API, Turnstile Controller API (mocked in `mock-servers/`) |

## System context (C4 Level 1)

```text
                    +------------------+
                    |   Employees /    |
                    | Supervisors / HR |
                    | Security / Admin |
                    |   Executives     |
                    +--------+---------+
                             |
                             v
                    +------------------+
         +--------->|  TMC AAC System  |<---------+
         |          +--------+---------+          |
         |                   |                    |
         v                   v                    v
+----------------+  +----------------+  +------------------+
| Smartphone /   |  | PostgreSQL     |  | HR/Payroll API   |
| Web portal QR  |  | (attendance)   |  | Turnstile API    |
+----------------+  +----------------+  +------------------+
```

Actors interact via the web portal (and future mobile). Gate scanners trigger attendance events; the system unlocks turnstiles and later syncs attendance to HR before 12:00 PM on the 1st of each month.

## Containers (C4 Level 2)

| Container | Role |
|-----------|------|
| `frontend` | SPA (React + MUI): admin/HR/reporting UI, employee QR display & attendance monitor |
| `backend` | Spring Boot REST API: Clean Architecture modular monolith (`com.tmc.aac`) |
| `postgres` | Primary persistence |
| `redis` | Reserved (sessions/cache/realtime headcount in later increments) |
| `mock-servers` | Stand-in for HR sync and turnstile unlock APIs |

## Backend components (C4 Level 3)

Modular Clean Architecture / Ports & Adapters under `com.tmc.aac`:

- **`attendance`** — check-in orchestration (`CheckInUseCase`), query projection (`AttendanceQueryService`), Edge batch sync (`EdgeKioskSyncService`, `EdgeKioskCacheService`), and policies (`AntiPassbackPolicy`, `OfflineSyncTimestampPolicy`)
- **`identity`** — employee directory (`EmployeeService`), dynamic HMAC-SHA256 QR verification & issuance (`QrVerifier`, `QrTokenIssuanceService`)
- **`gate`** — gate directory (`GateService`), lane heartbeats (`EdgeKioskHeartbeatService`), and segregated turnstile ports (`ITurnstileCommandPort`, `ITurnstileStatusPort`)
- **`shift`** — shift window validation (`ShiftPolicy`)
- **`hrsync`** — HR/Payroll integration (`HrSyncService`, `IHrSyncPort`)
- **`reporting`** — monthly report scaffold (`ReportingService`)
- **`infrastructure`** — outermost ring (`config` including `DomainPolicyConfig`, `web` controllers/DTOs, `persistence` PostgreSQL + InMemory adapters, `adapter` HTTP clients)
- **`shared`** — framework- and module-independent `ApiResponse<T>` and domain exceptions

Dependency rule: `infrastructure` → `application`/`port`/`domain`/`shared` (DIP via interfaces), plus acyclic module DAG enforced by `BackendLayerRulesTest`. See [ADR 0003](../adr/0003-modular-monolith-clean-architecture.md) and [Backend coding rules](../rules/backend.md).

## Frontend structure

- `app/` — providers, theme, router  
- `pages/` — route-level screens  
- `components/` — layout and shared UI  
- `features/` — domain hooks/types (filled in later)  
- `api/` — HTTP client toward backend OpenAPI  

## Deployment view

Operator mode: build and run from the current checkout via `scripts/up-local` / `docker compose up --build`.

## Related docs

- [Functional context](./functional-context.md)  
- [Integration](./integration.md)  
- [Backend rules](../rules/backend.md)  
- [Frontend rules](../rules/frontend.md)  
- ADRs under [`docs/adr/`](../adr/)  
