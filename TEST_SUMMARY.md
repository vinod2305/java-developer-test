# Java Developer Test - Quick Summary

## Implementation Status

All phases complete. See [CANDIDATE_CHECKLIST.md](./CANDIDATE_CHECKLIST.md) for the full breakdown.

---

## Phase 2 — Core Requirements ✅

| Task | Endpoint | Status |
|------|----------|--------|
| User creation | `POST /api/users` | Done — validates name/email/role, returns 201 |
| Task creation | `POST /api/tasks` | Done — validates title/status enum/userId, returns 201 |
| Task update | `PUT /api/tasks/{id}` | Done — partial update, 404 if not found |
| Request logging | `RequestLoggingInterceptor` | Done — logs method/path/status/duration via SLF4J |

## Phase 3 — Advanced Requirements ✅

| Feature | Implementation |
|---------|----------------|
| Data persistence | H2 file-based database (`./data/appdb`) via Spring Data JPA |
| Caching with expiration | Caffeine cache, 60-second TTL, `@CacheEvict` on writes |
| Request validation middleware | `GlobalExceptionHandler` (`@RestControllerAdvice`) — handles malformed JSON, type mismatches |
| Enhanced health check | `GET /health` returns `status`, `version`, `uptime`, `timestamp` |

## Phase 4 — Code Quality ✅

| Area | Details |
|------|---------|
| Tests | 45 tests — `DataStoreTest` (17 unit), `UserControllerTest` (12), `TaskControllerTest` (16) |
| Documentation | Javadoc on all key classes/methods; API reference in `java-backend/README.md` |
| Code organisation | Packages: `controller`, `service`, `repository`, `dto`, `model`, `filter`, `interceptor`, `exception`, `config` |
| Error handling | Specific 400 messages per field; 404 with body; 500 via `@RestControllerAdvice`; nothing leaked |

## Phase 5 — Bonus Tasks ✅

| Feature | Implementation |
|---------|----------------|
| API key authentication | `ApiKeyAuthFilter` — `X-API-Key` header on `/api/**`; enabled via `api.auth.enabled=true` |
| Rate limiting | `RateLimitFilter` — sliding window 60 req/min per IP; `X-RateLimit-*` response headers |
| Metrics/observability | Spring Boot Actuator — `/actuator/health` (DB + disk), `/actuator/metrics` (59 metrics) |
| Database integration | Spring Data JPA + H2; `UserRepository`, `TaskRepository`; H2 console at `/h2-console` |

---

## Evaluation Criteria

- **60%** — Technical correctness and code quality
- **25%** — Java/Spring best practices and idioms
- **15%** — Problem solving and architecture

## Full Details

See [TEST_REQUIREMENTS.md](./TEST_REQUIREMENTS.md) for the original requirements.  
See [GETTING_STARTED.md](./GETTING_STARTED.md) for setup and running instructions.
