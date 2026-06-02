# Java Backend

Spring Boot 2.7 REST API serving as the data source for the three-tier test project.

## Requirements

- Java 11+ (tested on Java 17 / Temurin)
- Maven 3.6+ (`brew install maven` on macOS)

## Running

```bash
mvn spring-boot:run
# Server starts on http://localhost:8080
```

## Running Tests

```bash
mvn test
# 51 tests: 23 unit (DataStoreTest) + 28 controller (UserControllerTest + TaskControllerTest)
```

---

## API Reference

### Health

| Method | Path | Description |
|--------|------|-------------|
| GET | `/health` | Returns `{"status":"ok","message":"..."}` |

---

### Users

#### GET /api/users
Returns all users.

**Response 200**
```json
{ "users": [{ "id": 1, "name": "John Doe", "email": "john@example.com", "role": "developer" }], "count": 1 }
```

#### GET /api/users/{id}
**Response 200** — user object  
**Response 404** — `{"error": "User not found"}`

#### POST /api/users
Creates a new user.

**Request body**
```json
{ "name": "Alice", "email": "alice@example.com", "role": "developer" }
```

| Field | Required | Validation |
|-------|----------|------------|
| `name` | yes | non-blank |
| `email` | yes | must contain `@` with a `.` after it |
| `role` | yes | non-blank |

**Response 201** — created user with assigned `id`  
**Response 400** — `{"error": "<first failing rule>"}`

---

### Tasks

#### GET /api/tasks
Returns all tasks. Supports optional query params:

| Param | Example | Effect |
|-------|---------|--------|
| `status` | `?status=pending` | Filter by status |
| `userId` | `?userId=1` | Filter by user |

Valid status values: `pending`, `in-progress`, `completed`

**Response 200**
```json
{ "tasks": [{ "id": 1, "title": "Implement auth", "status": "pending", "userId": 1 }], "count": 1 }
```

#### POST /api/tasks
Creates a new task.

**Request body**
```json
{ "title": "New task", "status": "pending", "userId": 1 }
```

| Field | Required | Validation |
|-------|----------|------------|
| `title` | yes | non-blank |
| `status` | yes | `pending`, `in-progress`, or `completed` |
| `userId` | yes | must reference an existing user |

**Response 201** — created task with assigned `id`  
**Response 400** — `{"error": "<first failing rule>"}`

#### PUT /api/tasks/{id}
Partially updates an existing task. Only provided fields are changed; omitted fields keep their current values.

**Request body** (all fields optional)
```json
{ "title": "Updated title", "status": "completed", "userId": 2 }
```

| Field | Validation (if provided) |
|-------|--------------------------|
| `status` | must be `pending`, `in-progress`, or `completed` |
| `userId` | must reference an existing user |

**Response 200** — updated task  
**Response 404** — `{"error": "Task not found"}`  
**Response 400** — `{"error": "<failing rule>"}`

---

### Stats

#### GET /api/stats
**Response 200**
```json
{ "users": { "total": 3 }, "tasks": { "total": 3, "pending": 1, "inProgress": 1, "completed": 1 } }
```

---

## Project Structure

```
src/main/java/com/developer/test/
├── Application.java
├── config/WebConfig.java               # Registers RequestLoggingInterceptor
├── controller/
│   ├── HealthController.java
│   ├── StatsController.java
│   ├── TaskController.java             # GET, POST /api/tasks; PUT /api/tasks/{id}
│   └── UserController.java             # GET, POST /api/users; GET /api/users/{id}
├── dto/
│   ├── CreateTaskRequest.java
│   ├── CreateUserRequest.java
│   ├── ErrorResponse.java              # {"error":"..."} for 4xx responses
│   ├── HealthResponse.java
│   ├── StatsResponse.java
│   ├── TasksResponse.java
│   ├── UpdateTaskRequest.java          # All fields nullable — partial update
│   └── UsersResponse.java
├── interceptor/
│   └── RequestLoggingInterceptor.java  # Logs method/path/status/duration per request
├── model/
│   ├── Task.java
│   └── User.java
└── service/
    └── DataStore.java                  # Thread-safe in-memory store
```

---

## Design Decisions

**Thread safety — `ConcurrentHashMap` + `AtomicInteger`**  
Spring MVC handles each request on a separate thread. `ConcurrentHashMap` allows concurrent reads and fine-grained locking per key without blocking the entire map. `AtomicInteger.getAndIncrement()` generates unique IDs without a `synchronized` block.

**Inline validation instead of `@Valid` + `@ControllerAdvice`**  
Each check returns a specific error message (`"Email is required"` vs `"UserId is required"`). Bean Validation with a `@ControllerAdvice` produces the same behaviour but distributes the rules across annotations, the DTO, and an advice class — harder to read all constraints for one endpoint at a glance.

**`HandlerInterceptor` for logging instead of a servlet `Filter`**  
Interceptors run inside Spring's `DispatcherServlet` and have access to the resolved handler — useful if per-controller logging is needed later. A servlet `Filter` runs before routing and cannot access Spring's handler context.

**Partial updates on `PUT /api/tasks/{id}`**  
Only non-null fields from the request body are applied. This is technically PATCH semantics under a PUT route but matches the requirement of "support partial updates" while keeping the API simple — no need for a separate PATCH endpoint.
