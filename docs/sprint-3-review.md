# Sprint 3 – Review and Retrospective

**Period:** Sprint 3, project days 9 to 13 (dates: see `docs/time-log.md`)  
**Sprint goal:** SOAP integration, resilience demonstrated, complete Docker Compose environment, and automated tests.

---

## 1. Sprint Review – What Was Delivered

| User Story | Result | Evidence |
|---|---|---|
| **US-16 – SOAP ticket creation for CRITICAL vulnerabilities** | Done (day 9) | A CRITICAL vulnerability creates a SOAP ticket and transitions to `CREATED` with its `ticketId`. The `assetName` field was added to the import request. |
| **US-21 – Retry, circuit breaker and PENDING fallback** | Done (day 10) | Retry (3 attempts, 1 s then 2 s), circuit breaker (window of 10, 50% failure threshold, 10 s open duration, minimum 5 calls). Checks R1 to R6 passed. |
| **US-24 – Reprocessing of PENDING tickets** | Done (day 10, pulled forward from Sprint 4) | Automatic retry every 15 seconds, batch size of 20. Complete failure demonstration and checks P1 to P5. |
| **US-17 – Report per asset** | Done (day 11) | `report-service` on port 8086, with `POST /api/v1/reports` and `GET /api/v1/reports`. Reports include counts per severity and open tickets. Checks V3 to V8 passed. |
| **US-18 – Resilience on report → vulnerability communication** | Done (day 11) | Retry and circuit breaker implemented. Failure demonstration: 503 after approximately 3 seconds, immediate 503 when the circuit is open, and recovery after restarting the dependency. |
| **US-20 – Explicit timeout on every network call** | Done (day 11) | gRPC deadlines: 5 s and 30 s; REST: 3 s; SOAP: 3 s; report → vulnerability: 2 s per attempt; gateway: 10 s. |
| **US-25 – Multi-stage Dockerfile for each service** | Done (day 11) | Every service has a multi-stage Dockerfile. `report-service` was the last one added, using a Maven build stage, JRE Alpine runtime and non-root user. |
| **US-26 – Complete Docker Compose environment** | Done (day 12) | Healthchecks and `depends_on` with `service_healthy`. Cold start (`docker compose down -v` followed by `up`) brings all services to `healthy`. Only the gateway is published on `127.0.0.1:8081`. Clean-machine proof planned for day 14. |
| **US-22 – Actuator and stdout logging** | Done (day 12) | Actuator exposes only `health` and `info`. Application logs are written to standard output. |
| **US-23 – Configuration through environment variables** | Done (day 12) | Complete `.env.example`; `.env` is not tracked by Git; no secrets committed to the repository. |
| **US-27 – Unit tests of business logic** | Done (day 13) | Unit-test classes are present across all six services. The reported `mvnw test` executions completed with `BUILD SUCCESS`. |
| **US-28 – Integration tests for the three communication styles** | Done (day 13) | REST integration test in `report-service`, SOAP integration test in `ticketing-service`, and gRPC integration test in `scan-service`. |
| **US-11 – OpenAPI export** | Done (day 13, carried over from Sprint 2) | OpenAPI 3.1.0 contracts exported for asset, vulnerability and report services under `contracts/openapi/`, using Springdoc OpenAPI. |

### 1.1 Story points

**Total completed: approximately 50 story points**, based on the backlog values:

- 40 points for stories planned in Sprint 3.
- 7 points carried over from Sprint 2: US-11, US-22 and US-23.
- 3 points pulled forward from Sprint 4: US-24.

US-25 and US-27 span several sprints. Their points may already have been partially counted in previous sprint reviews.

**Action:** verify the point accounting against `sprint-1-review.md` and `sprint-2-review.md` before treating the 50-point figure as the final cumulative velocity figure.

### 1.2 Actual time spent

| Work day | Time spent |
|---|---:|
| Day 9 | 5 h |
| Day 10 | 5 h |
| Day 11 | 5 h |
| Day 12 | 4 h |
| Day 13 | 5 h |
| **Total** | **24 h** |

Average: **4.8 hours per day**, compared with the planned 3 to 4 hours per day.

**Estimated velocity:** approximately 2 story points per hour, based on 50 points / 24 hours.

**Comparison with Sprint 2:** Sprint 2 delivered 21 completed points in approximately 19 hours (1.1 points/hour). Sprint 3 delivered approximately 50 points in 24 hours (2.1 points/hour), an estimated 89% increase. This comparison is indicative because Sprint 3 includes carried-over work, work pulled forward from Sprint 4 and stories spanning multiple sprints.

---

## 2. Test Results and Evidence

### 2.1 Unit tests and service test suites

The following complete test-suite results have been explicitly confirmed:

| Service | Tests executed | Failures | Errors | Result |
|---|---:|---:|---:|---|
| `asset-service` | 29 | 0 | 0 | BUILD SUCCESS |
| `vulnerability-service` | 36 | 0 | 0 | BUILD SUCCESS |
| `report-service` | 19 | 0 | 0 | BUILD SUCCESS |
| `ticketing-service` | 9 | 0 | 0 | BUILD SUCCESS |
| **Confirmed total** | **93** | **0** | **0** | **All passed** |

These 93 tests are the confirmed counts for the four services above. They are not necessarily the total number of tests executed across the entire Sprint 3.

The overall US-27 audit also reported successful `mvnw test` executions across the services.

### 2.2 Integration tests – US-28

The goal of US-28 was to have at least one integration test for each communication style.

| Communication style | Service | Coverage | Result |
|---|---|---|---|
| REST | `report-service` | Report API and report aggregation | 3 integration tests passed |
| SOAP | `ticketing-service` | CRITICAL ticket creation, LOW severity SOAP fault, unknown ticket SOAP fault | 3 integration tests passed |
| gRPC | `scan-service` | Integration test using a real gRPC server | Integration test class present; execution output should be retained as evidence |

The SOAP integration tests verify the custom fault codes `InvalidSeverity` and `TicketNotFound`.

The REST and SOAP integration-test files were committed and merged through PR #69.

**Evidence files:**

- `report-service/src/test/java/tn/vulntrack/report_service/ReportApiIntegrationTest.java`
- `ticketing-service/src/test/java/tn/vulntrack/ticketing_service/TicketSoapIntegrationTest.java`
- `scan-service/src/test/java/tn/vulntrack/scan_service/grpc/ScanGrpcIntegrationTest.java`

### 2.3 Unit-test audit – US-27

The audit identified test classes in all six services:

| Service | Test classes identified |
|---|---:|
| `asset-service` | 5 |
| `vulnerability-service` | 7 |
| `scan-service` | 4 |
| `ticketing-service` | 4 |
| `report-service` | 5 |
| `api-gateway` | 1 |
| **Total** | **26 classes** |

The gateway test class, `GatewayRoutingTest`, covers:

- Asset routing.
- Nested asset scan routing.
- Vulnerability routing, including paths and query parameters.
- Scan import routing.
- 404 responses for unknown paths.
- Actuator exposure restrictions.
- Actuator health reporting.

The number of test classes must not be confused with the number of test methods or the number of executed tests.

### 2.4 OpenAPI contract verification – US-11

Three OpenAPI contracts were exported:

- `contracts/openapi/asset-service.json`
- `contracts/openapi/vulnerability-service.json`
- `contracts/openapi/report-service.json`

Verification results:

| Service | OpenAPI version | Documented paths |
|---|---|---:|
| asset-service | 3.1.0 | 3 |
| vulnerability-service | 3.1.0 | 3 |
| report-service | 3.1.0 | 2 |
| **Total** | **3.1.0** | **8** |

Swagger UI is disabled. The gateway does not expose the OpenAPI endpoint: a request to `http://127.0.0.1:8081/v3/api-docs` returned HTTP 404, as expected.

### 2.5 Docker and operational verification

The complete Docker Compose environment was verified with all nine services in `healthy` state.

The cold-start scenario was tested using:

```powershell
docker compose down -v
docker compose up -d
docker compose ps
```

The expected result was that every service became healthy through its healthcheck and dependency configuration.

Only the gateway is published to the host:

```text
127.0.0.1:8081 -> gateway container port 8080
```

Other services and databases remain accessible only through the Docker Compose network.

---

## 3. Decisions Taken

- **D13 – Asset name in the import request:** `assetName` is included in the vulnerability import request.

- **D16 – Store the asset name with vulnerabilities:** `asset_name` is stored with each vulnerability so that ticket creation does not require an additional call to `asset-service`.

- **D14 – Report service port:** `report-service` runs on port 8086 and is not published on the host.

- **D15 – Circuit breaker minimum calls:** the circuit breaker requires at least 5 calls before it can open.

- **US-24 pulled forward:** automatic reprocessing of PENDING tickets was moved from Sprint 4 into Sprint 3 because the complete failure demonstration depends on this mechanism.

- **D17 – Definition of an open ticket:** a ticket is considered open when `ticketStatus = CREATED` and `status = OPEN`.

- **D18 – Fixed severity keys:** severity counts are stored with four fixed keys (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`), even when a count is zero.

- **D19 – Report for an unknown asset:** a report is generated even if the asset ID does not exist. `report-service` does not call `asset-service`.

- **D20 – Asset ID validation:** the `assetId` in a report request must be a UUID; otherwise, the API returns HTTP 400.

- **D21 – Generic failure response:** any failure from `vulnerability-service` is translated into a generic HTTP 503 response without exposing internal details.

- **D22 – Report-to-vulnerability timeout budget:** the timeout is 2 seconds per attempt. The worst case (3 attempts plus waits of 1 second and 2 seconds) is 9 seconds, below the gateway timeout of 10 seconds.

- **D23 – Retry policy:** only failures from `vulnerability-service` are retried. An already-open circuit is not retried and immediately returns HTTP 503.

- **Network exposure:** only the gateway is published to the host. All other services and databases are reachable only through the Compose network. The gRPC and SOAP demonstrations run through containers attached to this network.

---

## 4. Retrospective

### 4.1 What went well

- Resilience was demonstrated through real service failures, not only unit tests. When `ticketing-service` is stopped, ticket creation falls back to `PENDING`; after the service restarts, the ticket is automatically reprocessed and becomes `CREATED`.
- When `vulnerability-service` is stopped, `report-service` returns a clean 503 response. Once the circuit breaker opens, subsequent calls return 503 immediately. Normal operation resumes after the dependency restarts.
- A cold start (`docker compose down -v` followed by `docker compose up`) brings all services to `healthy` without manual intervention.
- Integration-test coverage was added for all three communication styles: REST, SOAP and gRPC.
- The timeout budget was calculated before implementation (D10 and D22), avoiding a gateway timeout that could hide the actual downstream error.
- OpenAPI contracts are now exported and versioned in the repository.
- The separation of US-11 and US-28 into two pull requests made the changes easier to review.

### 4.2 What slowed the work down

- PostgreSQL connection errors during `report-service` startup.
- REST errors when `vulnerability-service` was stopped, before the failure was translated into a clean 503 response.
- Understanding circuit-breaker counters: distinguishing calls actually executed from calls rejected because the circuit was already open. Retry wrapping the breaker also meant that one failing request could count as three calls.
- PowerShell confusion between a JSON array and an object containing a `.value` property.
- Keeping `report-service` accessible only from the Docker network, without publishing a host port.
- Docker startup and healthcheck waiting times.
- Local port conflicts, particularly around the gateway port.
- Git branch and pull-request separation during the final integration work.

### 4.3 One improvement for Sprint 4

Write report notes at the end of every work session in `docs/rapport-notes.md`.

The notes should contain:

- Technical decisions.
- Problems and their solutions.
- Important commands and test results.
- Screenshots and evidence.
- Demonstration scenarios and their outcomes.

This will make the final 8-to-12-page report an assembly of documented work rather than something reconstructed from memory at the end of the project.

---

## 5. Known Limitations

The following limitations remain known and should be documented in the final project report:

1. Vulnerability import is asynchronous and has no dedicated status endpoint.
2. Deleting an asset does not automatically delete its associated vulnerabilities.
3. Gateway errors retain the default Spring error response format.
4. API pagination is not implemented.
5. Spring-WS does not validate SOAP payloads against the XSD.
6. A scan remains in `RUNNING` until its findings stream is read.
7. gRPC communication inside the Docker network does not use TLS.
8. A SOAP Fault is not retried.
9. A report can be generated for an unknown asset ID, by design (D19).

These are documented limitations, not necessarily blockers for the current delivery scope.

---

## 6. Sprint 4 – Plan (Days 14 to 16 + one buffer day)

**Sprint goal:** documentation, final report, demonstration preparation and clean-machine verification.

| Day | Planned work | Expected result |
|---|---|---|
| **Day 14** | Postman collection, grpcurl and SOAP scripts, README, clean-machine test (US-29, US-30 and proof of US-26) | Reproducible setup and complete demonstration scripts |
| **Day 15** | Final report (US-31) | An 8-to-12-page technical report with architecture, decisions, tests, evidence and limitations |
| **Day 16** | Defence preparation, three rehearsals of the failure demonstration, merge to delivery branch and release tag (US-32) | Stable final demonstration and delivery candidate |
| **Buffer day** | Final fixes and delivery checks | All remaining issues resolved without compromising the demonstration |

### Demonstration priorities

The failure demonstration must be rehearsed three times.

The main scenarios are:

- Stop `ticketing-service`, create a CRITICAL ticket, observe `PENDING`, restart the service and verify the transition to `CREATED`.
- Stop `vulnerability-service`, call the report API and observe the 503 response.
- Verify the circuit-breaker behavior and recovery after restarting the dependency.
- Start the complete Compose environment and verify that every service becomes healthy.

### Release target

The planned final delivery tag is:

```text
v1.0.0
```

The release should only be tagged after the final verification, successful rehearsals and merge to the delivery branch.

### Bonus scope

Bonus features are removed from the current Sprint 4 scope.

They may be considered only if the sprint finishes early. They must never replace or jeopardize the three failure-demonstration rehearsals or the final delivery requirements.

---

## 7. Sprint 3 Conclusion

Sprint 3 delivered the main technical objectives: SOAP ticket integration, resilience mechanisms, automatic PENDING ticket reprocessing, report aggregation, explicit network timeouts, complete Docker Compose orchestration, operational configuration, OpenAPI contracts and automated tests.

The confirmed test-suite results include **93 tests across four services, with zero failures and zero errors**. The unit-test audit identified **26 test classes across six services**. Integration coverage was added for REST, SOAP and gRPC.

The final OpenAPI and integration-test changes were merged into `main` through:

- **PR #68:** OpenAPI contracts and Springdoc configuration (US-11).
- **PR #69:** REST and SOAP integration tests (US-28).

The local `main` branch was synchronized with `origin/main`, and the working tree was clean after the update.

The next priority is to complete the clean-machine verification, assemble the final technical report and rehearse the failure demonstrations before the final release.

**Sprint 3 status:** Main implementation and integration work delivered. Final delivery preparation continues in Sprint 4.

---

*End of Sprint 3 review.*