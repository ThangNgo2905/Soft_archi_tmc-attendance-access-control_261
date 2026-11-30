# Backend Coding Rules

Package root: `com.tmc.aac`.

## Layer dependency rules (Clean Architecture / Ports & Adapters)

Allowed inward dependencies:

```text
infrastructure  -> application, port, domain, shared   (web controllers, JPA/in-memory persistence, HTTP adapters, Spring config)
application     -> port, domain, shared                   (use cases / application services)
port            -> domain, shared                         (pure repository and external system interfaces)
domain          -> shared, pure upstream domain only      (entities, value objects, domain policies — zero Spring / JPA)
shared          -> (framework- and module-independent)    (ApiResponse, shared domain/application exceptions)
```

Acyclic business module DAG:

```text
identity, gate, shift, reporting, hrsync -> shared only
attendance -> identity, gate, shift, shared
```

Forbidden:

- Web controllers (`infrastructure.web`) importing `infrastructure.persistence`, `infrastructure.adapter`, `jakarta.persistence.*`, or `RestClient` directly
- `domain` or `port` packages importing `org.springframework.*` or `jakarta.persistence.*`
- `application` services importing `infrastructure.*` or `org.springframework.beans.factory.annotation.Value` (bind config in `infrastructure.config`)
- Circular module dependencies (enforced automatically by `BackendLayerRulesTest`)

## Package layout (aligned with Report Table 3.1)

```text
com.tmc.aac.attendance/      # Core check-in, query & Edge ingestion module
  domain/                    # AttendanceEvent, AttendanceEventView, ScanCommand, ScanResult, AntiPassbackPolicy,
                             # OfflineSyncTimestampPolicy, EdgeAttendanceEvent, EdgeBatchAck, EdgeCacheSnapshot,
                             # EdgeEmployeeAccess, EdgeCacheSettings, FactoryCodeMapper
  port/                      # IAttendanceRepository, IEdgeKioskEventRepository, IEdgeAttendanceProjectionPort
  application/               # CheckInUseCase, AttendanceQueryService, EdgeKioskSyncService, EdgeKioskCacheService

com.tmc.aac.shift/domain/    # ShiftPolicy
com.tmc.aac.identity/        # domain (Employee, QrVerifier, ParsedQrToken, QrTokenFormat, IssuedQrToken),
                             # port (IEmployeeRepository), application (EmployeeService, QrTokenIssuanceService)
com.tmc.aac.gate/            # domain (GateStation, GateDirection, TurnstileStatus, EdgeHeartbeat),
                             # port (IGateRepository, ITurnstileCommandPort, ITurnstileStatusPort, IEdgeKioskHeartbeatRepository),
                             # application (GateService, EdgeKioskHeartbeatService)
com.tmc.aac.reporting/       # application (ReportingService)
com.tmc.aac.hrsync/          # port (IHrSyncPort), application (HrSyncService)

com.tmc.aac.infrastructure/  # Outermost adapters & Spring wiring
  config/                    # DomainPolicyConfig, OpenApiConfig, RestClientConfig, SecurityConfig
  web/                       # *Controller, request/response DTOs, GlobalExceptionHandler, HealthInfoController
  persistence/               # Postgres*Repository (@Primary), InMemory*Repository, *JpaEntity, SpringData*JpaRepository, EdgeToAttendanceProjectionAdapter
  adapter/                   # HttpTurnstileAdapter (ITurnstileCommandPort + ITurnstileStatusPort), HttpHrSyncAdapter (IHrSyncPort)

com.tmc.aac.shared/          # Pure shared kernel (ApiResponse, shared exceptions)
```

## SOLID expectations

- **S** — single responsibility per use case/policy (`QrVerifier`, `ShiftPolicy`, `AntiPassbackPolicy`, `OfflineSyncTimestampPolicy`, `CheckInUseCase`, `AttendanceQueryService`, `QrTokenIssuanceService`, `EdgeKioskSyncService`, `EdgeKioskCacheService`, `EdgeKioskHeartbeatService`, `GateService`, `HrSyncService`)
- **O** — extend via new port/adapter implementations (`HttpTurnstileAdapter`, `PostgresAttendanceRepository`), not by editing core domain rules
- **L** — all port implementations (`Postgres*Repository` and `InMemory*Repository`) honor the exact interface contract, null-safety, limit clamping, and exception semantics
- **I** — narrow, role-specific ports (`ITurnstileCommandPort` vs `ITurnstileStatusPort`, `IEdgeKioskEventRepository` vs `IEdgeKioskHeartbeatRepository`, `IAttendanceRepository`, `IHrSyncPort`)
- **D** — application services depend only on `port` interfaces and injected domain policies via constructor injection (zero `new` on policies/adapters or `@Value` in `application`); `infrastructure` implements ports and binds configuration in `DomainPolicyConfig`

## Sharing context with coding agents (any tool)

**Single entry point:** [AGENTS.md](../../AGENTS.md) at the repo root.

All agents (any IDE/tool) start there. This file holds backend Clean Architecture layers, SOLID, and **Agent pre-flight** only — do not duplicate those into IDE configs. Tool stubs (`CLAUDE.md`, `.github/copilot-instructions.md`, local `.cursor/`) must only redirect to `AGENTS.md`.

## Agent pre-flight — answer before writing code

Before adding or changing backend code, the agent must **read this file** and briefly answer (in the chat or plan) the questions below. If any answer violates a rule, redesign before coding.

### Layers and packages

1. Which **business module** (`attendance`, `shift`, `identity`, `gate`, `hrsync`, `reporting`) or `infrastructure` ring owns this change?
2. Which **Clean Architecture layer** will each new type live in (`domain`, `port`, `application`, `infrastructure.{web,persistence,adapter,config}`)?
3. Do all new dependencies point inward (`infrastructure → application/port → domain`) and respect the acyclic module DAG?
4. Will any controller in `infrastructure.web` import a class from `infrastructure.persistence`, `infrastructure.adapter`, or talk to HTTP/DB directly? (Must be **no**.)

### SOLID — single responsibility (S)

5. What is the **one reason to change** for each new class you are adding?
6. If a use case does validation, persistence, and external calls in one block, how will you split domain policies (`AntiPassbackPolicy`, `ShiftPolicy`, `QrVerifier`) from orchestration (`CheckInUseCase`)?

### SOLID — open/closed (O)

7. Can the new behavior be added by a **new adapter** (`HttpTurnstileAdapter`, `PostgresAttendanceRepository`) or port method instead of editing unrelated use cases?
8. What would a second implementation of the same port look like (e.g. `PostgresAttendanceRepository` vs `InMemoryAttendanceRepository`)?

### SOLID — Liskov substitution (L)

9. For each new `port` implementation, does it honor the interface contract (no surprise exceptions, no weakening preconditions)?
10. If you return domain types from a repository, can callers rely on the same invariants as with existing implementations?

### SOLID — interface segregation (I)

11. Is the new `port` interface limited to what **one client** needs (`ITurnstileCommandPort` vs `ITurnstileStatusPort`), or are you creating a “god port”?
12. Can you split a wide interface into two smaller ports without breaking callers?

### SOLID — dependency inversion (D)

13. Does the `application` use case depend only on **`port` interfaces** and injected domain policies via constructor DI (no `new` on policies/adapters, and no `@Value` outside `infrastructure.config`)?
14. Are `domain` and `port` types free of Spring/JPA annotations?

### Done definition

15. Will `backend/mvnw.cmd -B test` (including `BackendLayerRulesTest`) pass after the change?
16. Did you avoid circular module imports?

## API conventions

- Base path: `/api/v1/...`
- Prefer `ApiResponse<T>` wrapper from `shared` for portal endpoints (raw JSON only for Edge Kiosk `HttpCoreAdapter` wire contracts)
- Validation via Jakarta Validation on request DTOs
- Document with springdoc OpenAPI

## Persistence

- Flyway migrations under `src/main/resources/db/migration`
- JPA entities map tables in `infrastructure.persistence`; schema owned by Flyway (`ddl-auto=validate`)

## Security (current)

- Permit-all for API/docs/health in scaffold (see ADR 0002)
- Do not log secrets; future auth must not break layer rules

## Testing

- Unit-test use cases and policies with `InMemory*Repository` or mocked ports
- Slice/contract tests for controllers (`MockMvc`) and architecture boundary enforcement (`BackendLayerRulesTest`)
- `mvnw -B test` must pass in CI
