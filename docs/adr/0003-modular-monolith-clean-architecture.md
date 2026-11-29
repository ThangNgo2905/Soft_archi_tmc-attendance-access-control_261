# ADR 0003: Modular Monolith with Clean Architecture (Ports & Adapters) + Edge Kiosk

## Status

Accepted

## Context

In Milestone 2, the Core Backend grew beyond early structure scaffolding to support:

- HMAC-SHA256 Dynamic QR issuance and verification
- Shift window, anti-passback, and offline Store-and-Forward validation
- Append-only persistence prior to turnstile unlock (`@Transactional` + rollback on unlock failure)
- Edge Kiosk cache distribution, lane heartbeat tracking, and idempotent batch ingestion

Keeping technical layered packages under `com.tmc.aac.features.*` blurred business module ownership and mixed Spring `@Value`/HTTP/JPA concerns inside domain and application logic, contradicting both SOLID principles and the team architecture specification.

## Decision

Adopt a **single deployable Modular Monolith** structured around **Clean Architecture / Ports & Adapters** under package root `com.tmc.aac`, paired with **Edge Kiosk** autonomy at factory gates:

- **Business modules:** `attendance`, `identity`, `gate`, `shift`, `hrsync`, `reporting`
- **Inner layers (framework-free):**
  - `*.domain` — entities, value objects, pure domain policies (`QrVerifier`, `ShiftPolicy`, `AntiPassbackPolicy`, `OfflineSyncTimestampPolicy`)
  - `*.port` — pure repository and external integration interfaces (`IAttendanceRepository`, `IEmployeeRepository`, `IGateRepository`, `ITurnstileCommandPort`, `ITurnstileStatusPort`, `IHrSyncPort`, `IEdgeKioskEventRepository`, `IEdgeKioskHeartbeatRepository`, `IEdgeAttendanceProjectionPort`)
- **Application layer:** `*.application` — use cases and application services injected via pure constructor DI (no `@Value`, no `infrastructure.*` imports)
- **Outermost ring:** `com.tmc.aac.infrastructure.{config,web,persistence,adapter}` — Spring configuration (`DomainPolicyConfig`), REST controllers & DTOs, PostgreSQL JPA / In-Memory repositories, and external HTTP adapters (`HttpTurnstileAdapter`, `HttpHrSyncAdapter`)
- **Shared kernel:** `com.tmc.aac.shared.{api,exception}` — framework- and module-independent response envelope and exceptions
- **Acyclic module DAG:**
  - `identity`, `gate`, `shift`, `reporting`, `hrsync` → `shared` only
  - `attendance` → `identity`, `gate`, `shift`, `shared`
- **Automated enforcement:** `BackendLayerRulesTest` verifies inward dependency rules and acyclic module boundaries on every CI/Maven test run without re-introducing Spring Modulith runtime complexity.

## Consequences

**Positive**

- Enforces strict SOLID compliance (`SRP`, `OCP`, `LSP`, `ISP`, `DIP`) with compile/test-time architecture checks
- Preserves a single deployable backend artifact (ADR 0001 simplicity) while providing explicit module boundaries for future extraction if load grows
- Decouples core business policies from Spring properties, JPA entities, and turnstile/HR HTTP protocols

**Negative**

- Additional mapping classes between JPA entities, domain models, and web DTOs
- Cross-module reads/writes stay synchronous in-process in this phase (Transactional Outbox & Background Worker deferred to a later increment)
