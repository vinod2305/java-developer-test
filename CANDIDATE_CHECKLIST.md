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

- [x] Data persistence (JSON file — serialises to `./data/datastore.json` on every write, loads on startup)
- [x] Caching layer with expiration (Caffeine, 60-second TTL, cache evicted on all writes)
- [x] Request validation middleware/filter (`@RestControllerAdvice` — handles malformed JSON, wrong path variable types, unhandled exceptions)
- [x] Enhanced health check (`GET /health` now returns `version`, `uptime`, and `timestamp`)
- [ ] Other advanced features

## Phase 4: Code Quality

### Testing
- [x] Unit tests for service/data store (23 tests in `DataStoreTest`)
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
- [x] Tests written and passing (51 tests, 0 failures)
- [x] Documentation updated
- [ ] Code review notes (optional)

## Notes

### Architecture
Three-tier: React (5173) → Node.js/Express (3000) → Java Spring Boot (8080)

### Design Decisions
- **Thread safety**: `ConcurrentHashMap` + `AtomicInteger` — fine-grained locking without blocking the whole store
- **Inline validation**: explicit per-field error messages instead of `@Valid` + `@ControllerAdvice`
- **Partial updates on PUT**: null fields in `UpdateTaskRequest` are skipped, matching the "support partial updates" requirement
- **HandlerInterceptor for logging**: runs inside DispatcherServlet, has access to handler context vs. a servlet Filter
- **JSON file persistence**: zero extra dependencies (Jackson already available); file written on every mutation, loaded at startup
- **Caffeine cache**: TTL-based expiration (60s) as a safety net; `@CacheEvict` on all writes for immediate consistency

### Test Coverage
- `DataStoreTest` (23): pure unit tests, `new DataStore("", objectMapper)` for full isolation
- `UserControllerTest` (12): `@WebMvcTest` + `@MockBean DataStore`
- `TaskControllerTest` (16): `@WebMvcTest` + `@MockBean DataStore`
- Total: **51 tests, 0 failures**

### Git History
```
8186077 Add Phase 3: persistence, caching, enhanced health check, exception handling
7ccf64f Add Javadoc and update API documentation
4208258 Add unit and integration tests for Phase 2 (51 tests, all passing)
dcddf31 Add Phase 2: POST/PUT endpoints and request logging
13152c7 Initial project setup — three-tier boilerplate
```
