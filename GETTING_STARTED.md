# Getting Started - Java Developer Test

Welcome! This guide will help you get started with the **Java** test project.

## Step 1: Read the Requirements

1. **Start here**: Read [TEST_REQUIREMENTS.md](./TEST_REQUIREMENTS.md) for complete Java test requirements
2. **Quick reference**: Check [TEST_SUMMARY.md](./TEST_SUMMARY.md) for a quick overview
3. **Track progress**: Use [CANDIDATE_CHECKLIST.md](./CANDIDATE_CHECKLIST.md) to track your work

## Step 2: Set Up Your Environment

### Prerequisites

- **Java 11 or higher** (Java 17 / Temurin recommended)
  ```bash
  java -version
  ```

- **Maven 3.6+**
  ```bash
  mvn -version
  # macOS: brew install maven
  ```

- **Node.js 16 or higher**
  ```bash
  node --version
  npm --version
  ```

### Install Dependencies

From the `java-test/` folder:

1. **Java Backend**
   ```bash
   cd java-backend
   mvn clean package
   ```

2. **Node.js Backend**
   ```bash
   cd ../node-backend
   npm install
   ```

3. **React Frontend**
   ```bash
   cd ../react-frontend
   npm install
   ```

## Step 3: Start the Services

**Important**: Start services in this order:

### Terminal 1: Java Backend
```bash
cd java-backend
mvn spring-boot:run
# OR: java -jar target/java-backend-1.0.0.jar
```
You should see: `Started Application in ... seconds` — server on `http://localhost:8080`.

### Terminal 2: Node.js Backend
```bash
cd node-backend
npm start
```
You should see: `Node.js backend server running on http://localhost:3000`.

### Terminal 3: React Frontend
```bash
cd react-frontend
npm run dev
```
You should see: `Local: http://localhost:5173`.

## Step 4: Verify Everything Works

1. **Open the frontend**: http://localhost:5173
   - Users and tasks should be displayed
   - Health status should show "ok"

2. **Test Java backend directly**:
   ```bash
   curl http://localhost:8080/health
   curl http://localhost:8080/api/users
   curl http://localhost:8080/api/tasks
   curl http://localhost:8080/actuator/health   # Actuator endpoint
   ```

3. **Test Node.js backend** (full chain):
   ```bash
   curl http://localhost:3000/health
   curl http://localhost:3000/api/users
   ```

## Step 5: Understand the Codebase

### Java Backend Structure

```
java-backend/src/main/java/com/developer/test/
├── Application.java              # Entry point (@SpringBootApplication, @EnableCaching)
├── config/
│   └── WebConfig.java            # Registers RequestLoggingInterceptor
├── controller/
│   ├── HealthController.java     # GET /health
│   ├── StatsController.java      # GET /api/stats
│   ├── TaskController.java       # GET, POST /api/tasks; PUT /api/tasks/{id}
│   └── UserController.java       # GET, POST /api/users; GET /api/users/{id}
├── dto/                          # Request/response shapes
│   ├── CreateTaskRequest.java
│   ├── CreateUserRequest.java
│   ├── ErrorResponse.java        # {"error":"..."} for 4xx responses
│   ├── HealthResponse.java
│   ├── StatsResponse.java
│   ├── TasksResponse.java
│   ├── UpdateTaskRequest.java    # All fields nullable — partial update
│   └── UsersResponse.java
├── exception/
│   └── GlobalExceptionHandler.java  # @RestControllerAdvice — malformed JSON, type mismatches
├── filter/
│   ├── ApiKeyAuthFilter.java     # X-API-Key auth on /api/** (enable via api.auth.enabled=true)
│   └── RateLimitFilter.java      # Sliding-window 60 req/min per IP; X-RateLimit-* headers
├── interceptor/
│   └── RequestLoggingInterceptor.java  # Logs method/path/status/duration for every request
├── model/
│   ├── Task.java                 # @Entity — persisted to H2
│   └── User.java                 # @Entity — persisted to H2
├── repository/
│   ├── TaskRepository.java       # JpaRepository + findByStatus, findByUserId, countByStatus
│   └── UserRepository.java       # JpaRepository
└── service/
    └── DataStore.java            # Service layer — JPA repos + Caffeine caching
```

### Implemented Endpoints

| Method | Path | Description |
|--------|------|-------------|
| GET | `/health` | Health + uptime + version |
| GET | `/api/users` | All users |
| GET | `/api/users/{id}` | Single user (404 if not found) |
| POST | `/api/users` | Create user — validates name/email/role |
| GET | `/api/tasks` | All tasks (filter via `?status=` / `?userId=`) |
| POST | `/api/tasks` | Create task — validates title/status enum/userId |
| PUT | `/api/tasks/{id}` | Partial update — 404 if not found |
| GET | `/api/stats` | Aggregate counts by status |
| GET | `/actuator/health` | Spring Boot health (DB + disk) |
| GET | `/actuator/metrics` | 59 JVM + HTTP metrics |
| GET | `/actuator/info` | App name/version |
| GET | `/h2-console` | H2 database console (dev only) |

### Running Tests

```bash
mvn test
# 45 tests: DataStoreTest (17) + UserControllerTest (12) + TaskControllerTest (16)
```

## Step 6: Key Configuration

All settings in `java-backend/src/main/resources/application.properties`:

```properties
# API key auth (off by default)
api.auth.enabled=false
api.keys=dev-key-abc123,admin-key-xyz789

# Rate limiting
rate.limit.requests-per-minute=60

# H2 database (file-based — data persists across restarts)
spring.datasource.url=jdbc:h2:file:./data/appdb

# Cache (Caffeine, 60-second TTL)
spring.cache.caffeine.spec=maximumSize=500,expireAfterWrite=60s
```

To enable API key auth:
```bash
java -jar target/java-backend-1.0.0.jar --api.auth.enabled=true --api.keys=my-secret-key
# Then: curl -H "X-API-Key: my-secret-key" http://localhost:8080/api/users
```
