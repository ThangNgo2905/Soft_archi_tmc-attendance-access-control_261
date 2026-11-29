# External Integrations

The AAC system depends on two external systems already operated by TMC. In development and CI, they are replaced by [`mock-servers/`](../../mock-servers/).

## Turnstile Controller API

**Purpose:** Unlock a physical gate after a successful QR access check, and query transaction command outcomes during recovery.

| Item | Value |
|------|--------|
| Mock base URL | `http://mock-servers:4000` (Docker) / `http://localhost:4000` (host) |
| Unlock endpoint | `POST /api/turnstile/unlock` |
| Unlock request | `{ "gateId": string, "transactionId": string }` |
| Unlock success | `{ "success": true, "status": "OPEN_CONFIRMED" }` |
| Status query | `GET /api/v1/commands/{transactionId}` (`outcome`: `OPEN_CONFIRMED` / `DENIED` / `NOT_FOUND`) |

Ports (`gate.port`): `ITurnstileCommandPort`, `ITurnstileStatusPort` (ISP).  
Adapter (`infrastructure.adapter`): `HttpTurnstileAdapter`, wired into `CheckInUseCase` and `GateService` (`IntegrationController`).

## HR / Payroll Sync API

**Purpose:** Transmit attendance batches for reconciliation (must be ready before 12:00 PM on the 1st of each month).

| Item | Value |
|------|--------|
| Mock base URL | same as above |
| Endpoint | `POST /api/hr/sync` |
| Request body | `{ "records": [ ... ] }` |
| Success | `{ "success": true, "count": number }` |

Port (`hrsync.port`): `IHrSyncPort`. Adapter (`infrastructure.adapter`): `HttpHrSyncAdapter`, wired into `HrSyncService` (`IntegrationController`).

## Edge Kiosk Core Ingestion API

For Edge Kiosk (`:8090`) Store-and-Forward synchronization (`GET /api/v1/cache`, `POST /api/v1/events/batch`, `POST /api/v1/heartbeat`), see [Contract Integration Specification](../Task_Backend_Core/contract-integration.md).

## Configuration

Backend properties (examples):

```properties
tmc.integration.turnstile.base-url=http://localhost:4000
tmc.integration.hr.base-url=http://localhost:4000
```

In Docker Compose, override to `http://mock-servers:4000`.

## Future work

- Idempotent unlock and sync with retry/backoff  
- Scheduled monthly export job  
- Replace mock URLs with production endpoints and authentication  
