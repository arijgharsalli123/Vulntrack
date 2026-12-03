# Sprint 2 - Review and Retrospective

**Dates:** Planned for 25 November - 1 December 2026, extended to 3 December 2026 following the revised plan of 29 November. Completed on 3 December 2026.

**Sprint goal:** Deliver the first end-to-end flow through the API Gateway: create an asset, launch a scan, import findings and retrieve stored vulnerabilities.

**Result:** Goal reached. A client can use the API Gateway as the single entry point from the Windows host at `http://localhost:8081/api/v1/...`. The Gateway listens on port `8080` inside Docker; Compose maps host port `8081` to container port `8080`.

## 1. Sprint review - Delivered stories

| Story | Result | Evidence |
|---|---|---|
| US-10 - Asset CRUD | Done | Five REST routes; 201, 200, 204, 400, 404 and 409 responses; unit tests and REST integration test; data persisted after restart |
| US-12 - Launch a scan | Done | `POST /api/v1/assets/{id}/scans` returns 202 with a scanId; gRPC deadline of 5 seconds; 503 handling when scan-service is unavailable or exceeds its deadline |
| US-13 - Import scan findings | Done | `POST /api/v1/scan-imports` returns 202 and imports in the background; duplicate imports do not create duplicate vulnerabilities; unique asset + CVE constraint |
| US-14 - Consult and filter vulnerabilities | Done | Filters for assetId, severity and ticketStatus; GET by ID; PATCH vulnerability status (OPEN or FIXED); 400 and 404 error handling |
| US-15 - ticketStatus field | Done | NONE, PENDING and CREATED values exposed and filterable; PENDING and CREATED workflow updates are completed in US-21 and US-16 respectively |
| US-19 - API Gateway | Done | Routes for `/api/v1/assets/**`, `/api/v1/vulnerabilities/**` and `/api/v1/scan-imports/**`; seven routing tests |

## 2. Stories spanning multiple sprints

These stories are counted as complete only when all their acceptance criteria are met.

| Story | State |
|---|---|
| US-11 - Validation, advice and OpenAPI | Partial: validation and ProblemDetail error responses implemented in asset-service and vulnerability-service; OpenAPI export remains |
| US-20 - Network timeouts | Partial: gRPC deadlines (5 seconds for scan start, 30 seconds for stream), REST client timeouts (3 seconds connect/read) and Gateway timeout (10 seconds); SOAP timeout remains for US-16 |
| US-22 - Actuator and logs | 5 of 6 application services covered; remaining service is report-service |
| US-23 - Environment configuration | Service hosts and ports configured through Compose; no secrets committed; report-service configuration and `.env.example` still need completion |
| US-25 - Multi-stage Dockerfiles | 5 of 6 application services covered; report-service Dockerfile remains |
| US-26 - Complete Compose | Partial: three PostgreSQL databases and five application services are configured; report-service and final exposure review remain |
| US-27 - Unit tests | Tests implemented for ticketing, scan, vulnerability and asset services |
| US-28 - Integration tests | SOAP, gRPC and REST integration tests implemented; Gateway routing tested with fake backends |

## 3. Sprint results and metrics

**Points completed in Sprint 2:** 21
- US-10: 5 points
- US-12: 3 points
- US-13: 5 points
- US-14: 3 points
- US-15: 2 points
- US-19: 3 points

**Cumulative progress:** 47 of 108 mandatory points.

**Tests:** scan-service: 13; vulnerability-service: 19; asset-service: 29; api-gateway: 7; plus ticketing-service tests.

**Real time spent:** about 19 h (total recorded for Sprint 2 in `docs/time-log.md`).

**Velocity:** about 1.1 points/hour counting only the 21 finished points, about 1.5 points/hour counting the delivered parts of US-11, US-22, US-25, US-26, US-27 and US-28 (about 8 more points).

**Needed for the rest:** about 42 effective points in 8 working days (4 to 11 December, about 32 h at 4 h/day), so about 1.3 points/hour. The observed velocity is below this target for completed points alone, but above it when delivered partial work is included. The plan therefore has limited margin and depends on completing the remaining acceptance criteria without delays.

## 4. Technical decisions

- **D7 - Unknown scanId:** An unknown scanId submitted to `POST /api/v1/scan-imports` returns 400 rather than 404 because the requested operation is an import, not retrieval of a scan resource.
- **D8 - Vulnerability service unavailable:** If vulnerability-service becomes unavailable after a scan starts, asset-service returns 503 with the scanId and indicates that the client can retry `POST /api/v1/scan-imports`. Import idempotence makes retries safe.
- **D9 - Background import:** The import runs asynchronously. The 202 response is sent after a quick check that the scan exists, so an invalid scanId or unavailable scan-service is reported immediately.
- **D10 - Timeout hierarchy:** The 5-second gRPC deadline and 3-second REST timeout in asset-service are below the Gateway's 10-second timeout. This prevents the Gateway from timing out before the downstream service can return its own error.
- **D11 - Gateway technology:** Spring Cloud Gateway 5, using release train 2025.1.4, with the reactive server and Spring Boot 4.1.2. A single `/api/v1` prefix is used. Only health and info are exposed by Actuator.
- **D12 - Port exposure:** Published service ports are bound to `127.0.0.1` for local development. The final Compose configuration should expose only the Gateway externally. The Gateway is published on host port `8081` (container port `8080`) because Windows host port `8080` is occupied by the local Oracle TNS Listener process (`TNSLSNR`, PID `5052`).

## 5. Resilience tests

| Scenario | Observed result |
|---|---|
| scan-service stopped, scan launched through asset-service | HTTP 503 |
| scan-service paused with Docker Compose, scan launched | HTTP 503 after approximately 5 seconds (gRPC deadline) |
| vulnerability-service stopped after scan start | HTTP 503 with scanId; manual import can subsequently return 202 when the service is available |
| asset-service stopped, request sent through Gateway | Exact HTTP status not recorded in the available test output |
| asset-service paused, request sent through Gateway | HTTP 504 after approximately 9.79 seconds (Gateway timeout of 10 seconds) |

## 6. Known limitations

- Scan import runs in the background. A failure after the 202 response is currently visible in service logs only; there is no import-status endpoint.
- Deleting an asset does not delete its vulnerabilities because each service owns its database and there is no cross-service transaction.
- Gateway errors use the default Spring JSON error format rather than ProblemDetail.
- Asset and vulnerability list endpoints do not yet support pagination.
- Backend ports remain published on localhost for development; the final deployment configuration should expose only the Gateway.
- From Sprint 1: Spring-WS does not validate request payloads against the XSD; a scan remains RUNNING until a client reads the stream; gRPC runs without TLS inside the Docker network.

## 7. Retrospective

### What went well

- Tests using mocked network clients or fake HTTP backends are fast and validate HTTP contracts without requiring all services to run.
- Failure scenarios were tested by stopping and pausing containers, with measured timeout behavior: approximately 5 seconds for the gRPC deadline and 10 seconds for the Gateway.
- Daily checkpoint tables helped track progress, and stories were closed as soon as their acceptance criteria were met.
- ProblemDetail provides a consistent error format across the REST services.

### What slowed development

- Docker availability: scan-service and vulnerability-service sometimes remained in starting or unhealthy states before becoming healthy.
- Stop, pause and restart tests required several checks, and timeout scenarios required waiting for the configured deadlines.
- PowerShell handling of HTTP responses, arrays and errors required several corrections.
- Idempotence testing required comparing vulnerability counts before and after a repeated import.
- Port conflict: a local PostgreSQL instance on Windows was already listening on `127.0.0.1:5433`. The Docker database was therefore published on host port 5434 while retaining container port 5432.
- `mvnw spring-boot:run` does not automatically load `.env`; environment variables had to be loaded manually in PowerShell for local runs.
- `POSTGRES_USER` and `POSTGRES_PASSWORD` are applied when a PostgreSQL volume is first initialized. The existing vuln-db volume therefore needed to be recreated when its initial credentials were incorrect.
- Mixing the host database port (5434) with the internal Compose port (5432) caused configuration errors.
- Reading an old log after a fix caused confusion. Logs should be checked again after restarting the service, including their timestamps.

### Improvement for Sprint 3

Add `scripts/load-env.ps1` to load `.env` into the current PowerShell session without printing secrets. Document host ports versus container ports in the README. Before analyzing a log, verify its timestamp and reproduce the issue with a fresh run.

## 8. Sprint 3 plan

**Planned period:** 4 - 8 December 2026 (5 working days). Sprint 4 (9 - 11 December) covers the fresh-machine test, README, report and defence preparation; 12 December is the buffer.

**Goal:** A CRITICAL finding creates a SOAP ticket. If ticketing-service is unavailable, the finding is saved with PENDING status within the configured timeout. The complete Compose environment starts successfully with one command.

**Planned order:**

1. SOAP client for CRITICAL findings (US-16).
2. Network timeouts, retry, circuit breaker and PENDING fallback (US-20, US-21).
3. Reprocessing of PENDING tickets (US-24), needed for the defence scenario: stop ticketing-service, finding saved as PENDING, restart, ticket created.
4. Report aggregation and Resilience4j (US-17, US-18).
5. Complete Compose, Dockerfiles, Actuator and environment configuration (US-26, US-25, US-22, US-23).
6. Remaining unit and integration tests and OpenAPI export (US-27, US-28, US-11).

**Checkpoint:** Review and tag `v0.3.0` on 8 December.

If the schedule slips, reduce scope in this order: bonus work, non-essential report-service details, then non-essential polish. Do not cut SOAP ticket creation with resilience, US-24 PENDING reprocessing, complete Compose validation, or the fresh-machine test.