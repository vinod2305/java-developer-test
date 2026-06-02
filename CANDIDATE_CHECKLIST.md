# Java Candidate Checklist

Use this checklist to track your progress through the **Java developer** test.

## Phase 1: Setup (30 minutes)

- [x] Forked/cloned the repository or set up `java-test/`
- [x] Installed Java 11+
- [x] Installed Maven 3.6+
- [x] Installed Node.js 16+
- [x] Installed dependencies (`npm install` in `node-backend` and `react-frontend`)
- [x] Started Java backend on port 8080
- [x] Started Node.js backend on port 3000
- [x] Started React frontend on port 5173
- [x] Verified application works end-to-end
- [x] Tested existing endpoints manually

## Phase 2: Core Requirements (2–3 hours)

### User Creation Endpoint (`POST /api/users`)
- [x] Added endpoint in Java backend
- [x] Validates `name`, `email`, `role` fields
- [x] Validates email format
- [x] Generates unique ID
- [x] Returns 201 with created user
- [x] Returns 400 for invalid input
- [x] New users appear in `GET /api/users`

### Task Creation Endpoint (`POST /api/tasks`)
- [x] Added endpoint in Java backend
- [x] Validates `title`, `status`, `userId` fields
- [x] Validates status enum (`pending` / `in-progress` / `completed`)
- [x] Validates `userId` exists
- [x] Generates unique ID
- [x] Returns 201 with created task
- [x] Returns 400 for invalid input
- [x] New tasks appear in `GET /api/tasks`

### Task Update Endpoint (`PUT /api/tasks/{id}`)
- [x] Added endpoint in Java backend
- [x] Supports partial updates
- [x] Validates `status` if provided
- [x] Validates `userId` if provided
- [x] Returns 200 with updated task
- [x] Returns 404 if task not found
- [x] Returns 400 for invalid input

### Request Logging
- [x] Added logging for all Java backend requests
- [x] Logs HTTP method
- [x] Logs request path
- [x] Logs response status code
- [x] Logs response time/duration
- [x] Logs errors with context
- [x] Logs are readable and consistent

## Phase 3: Advanced Requirements (Optional)

- [x] Data persistence (H2 file-based database via Spring Data JPA — upgraded from JSON file in Phase 5; data survives restarts at `./data/appdb`)
- [x] Caching layer with expiration (Caffeine, 60-second TTL, cache evicted on all writes)
- [x] Request validation middleware/filter (`@RestControllerAdvice` — handles malformed JSON, wrong path variable types, unhandled exceptions)
- [x] Enhanced health check (`GET /health` now returns `version`, `uptime`, and `timestamp`)
- [ ] Other advanced features

## Phase 4: Code Quality

### Testing
- [x] Unit tests for service/data store (17 tests in `DataStoreTest`)
- [x] Integration tests for HTTP endpoints (`UserControllerTest`, `TaskControllerTest`)
- [x] Test error cases
- [x] Test edge cases

### Code Organization
- [x] Follows Java and Spring naming conventions
- [x] Methods are focused and single-purpose
- [x] Meaningful comments for complex logic
- [x] No unused code

### Error Handling
- [x] Appropriate HTTP status codes
- [x] Meaningful error messages
- [x] Errors logged with context
- [x] Internal errors not exposed to clients

### Documentation
- [x] Javadoc on key classes/methods
- [x] API endpoint documentation
- [x] Updated README
- [x] Design decisions documented

## Phase 5: Bonus Tasks (Optional)

- [x] Authentication/API keys (`ApiKeyAuthFilter` — `X-API-Key` header on `/api/**`; enabled via `api.auth.enabled=true`)
- [x] Rate limiting (`RateLimitFilter` — sliding window, 60 req/min per IP; `X-RateLimit-Remaining` header on every response)
- [x] Metrics/observability (Spring Boot Actuator — `/actuator/health`, `/actuator/metrics` (59 metrics), `/actuator/info`)
- [x] Database integration (H2 file-based + Spring Data JPA — `UserRepository`, `TaskRepository`; H2 console at `/h2-console`)

## Submission

- [x] All required features implemented
- [x] Code compiles without errors
- [x] All services run successfully
- [x] Tests written and passing (45 tests, 0 failures)
- [x] Documentation updated
- [x] Code review notes (optional)

## Notes

### Architecture
Three-tier: React (5173) → Node.js/Express (3000) → Java Spring Boot (8080)

### Design Decisions
- **Spring Data JPA + H2**: replaced in-memory `ConcurrentHashMap` with a file-backed H2 database so data survives restarts. JPA handles ID generation (`@GeneratedValue`) and type-safe queries via repository method naming conventions (`findByStatus`, `countByStatus`).
- **Inline validation over `@Valid`**: each controller validates fields explicitly and returns a specific error message per field (`"Email is required"`, `"UserId is required"`). Bean Validation with `@ControllerAdvice` would produce the same result but distributes rules across DTOs, annotations, and an advice class — harder to read all constraints for one endpoint at a glance.
- **Partial updates on `PUT /api/tasks/{id}`**: null fields in `UpdateTaskRequest` are skipped. Technically PATCH semantics under a PUT route, but matches the "support partial updates" requirement without adding a separate endpoint.
- **`HandlerInterceptor` for logging**: runs inside Spring's `DispatcherServlet`, giving access to the resolved handler — useful if per-controller or per-method log granularity is needed later. A `javax.servlet.Filter` runs before routing and doesn't have this context.
- **Caffeine cache**: 60-second TTL provides time-based safety net; `@CacheEvict(allEntries = true)` on every write ensures immediate consistency without waiting for expiry.
- **`ApiKeyAuthFilter` off by default**: `api.auth.enabled=false` means the app runs without any auth header requirements during development and testing. Flip to `true` in production via an environment variable — no code change needed.
- **Sliding-window rate limiter**: uses `ConcurrentHashMap.compute()` for atomic per-IP timestamp tracking without a global lock. Each IP gets its own `Deque<Long>` of request timestamps; entries older than 60s are evicted on each request.

### What I Would Improve With More Time
- **Email uniqueness**: the `users` table has a `unique` constraint on `email`, but the controller doesn't check for duplicates before saving — a `DataIntegrityViolationException` from JPA would currently bubble up as a 500. Would add a `userRepository.existsByEmail(email)` check and return a clean 409 Conflict.
- **Proper `@ManyToOne` relationship**: `Task.userId` is a plain `int` column rather than a JPA foreign key relationship. Adding `@ManyToOne` + `@JoinColumn` would let JPA enforce referential integrity at the database level and allow eager/lazy loading of the user object.
- **`@DataJpaTest` for repositories**: `TaskRepository`'s named query methods (`findByStatusAndUserId`, `countByStatus`) are auto-implemented by Spring Data and could be verified with in-memory JPA tests using `@DataJpaTest` to catch typos in method names before runtime.
- **Rate limiter memory growth**: the `requestLog` map grows indefinitely — one entry per unique IP ever seen. A scheduled cleanup of stale entries (IPs with no requests in the last window) would prevent unbounded memory growth in long-running deployments.
- **Structured logging**: current logs are plain text. Moving to JSON-formatted logs (e.g. with Logstash encoder) would make them machine-parseable for log aggregation tools like Elasticsearch or Datadog.
- **Spring Security**: the custom `ApiKeyAuthFilter` works but reinvents what Spring Security handles well (filter ordering, principal propagation, method-level security). Would migrate to Spring Security for a production service.

### Test Coverage
- `DataStoreTest` (17): `@ExtendWith(MockitoExtension.class)` with `@Mock` repositories — tests service-layer dispatch logic and partial-update semantics in isolation
- `UserControllerTest` (12): `@WebMvcTest` + `@MockBean DataStore` — HTTP layer only
- `TaskControllerTest` (16): `@WebMvcTest` + `@MockBean DataStore` — HTTP layer only
- Total: **45 tests, 0 failures**

### Git History
```
09a0c2e Add code review notes to submission checklist
59505a5 Update GETTING_STARTED and TEST_SUMMARY to reflect completed implementation
5f17ef4 Update checklist — Phase 5 bonus tasks complete
1977b25 Add Phase 5 bonus: API key auth, rate limiting, Actuator metrics, H2 database
0438adb Update candidate checklist — all phases complete
8186077 Add Phase 3: persistence, caching, enhanced health check, exception handling
7ccf64f Add Javadoc and update API documentation
4208258 Add unit and integration tests for Phase 2 (51 tests, all passing)
dcddf31 Add Phase 2: POST/PUT endpoints and request logging
13152c7 Initial project setup — three-tier boilerplate
```
