# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Credit Approval System is a full-stack application demonstrating a distributed workflow engine using Temporal. The system processes credit applications through an asynchronous workflow that allows operators to approve, reject, or request additional documents. It consists of a Spring Boot backend, React frontend, and integrates with a Temporal workflow server.

**Core components:**
- **Backend** (Spring Boot 3.5.4, Java 21): REST API, Temporal workflow orchestration, PostgreSQL persistence
- **Frontend** (React 18, Vite): Client application form, status checking, and operator dashboard
- **Infrastructure**: Docker Compose setup with Temporal server, PostgreSQL, and Temporal UI

## Development Setup

### Prerequisites
- Java 21 (backend)
- Node.js (frontend)
- Docker and Docker Compose

### Backend

**Build:**
```bash
cd backend
mvn clean compile
```

**Run locally:**
```bash
cd backend
mvn spring-boot:run
```
Backend runs on `http://localhost:9191`. Swagger UI available at `http://localhost:9191/swagger-ui.html`.

**Run tests:**
```bash
cd backend
mvn test
```

**View dependencies:**
```bash
cd backend
mvn dependency:tree
```

**Maven commands:**
- `mvn clean package` — Build JAR artifact
- `mvn -DskipTests clean package` — Skip tests during build

### Frontend

**Install dependencies:**
```bash
cd frontend
npm install
```

**Development server:**
```bash
cd frontend
npm run dev
```
Frontend runs on `http://localhost:5173`.

**Build for production:**
```bash
cd frontend
npm build
```

### Full Stack with Docker

**Start all services:**
```bash
docker-compose up
```

Services:
- Spring Boot API: `http://localhost:9191`
- Frontend (manual start): `http://localhost:5173` 
- Temporal Server: `localhost:7233`
- Temporal UI: `http://localhost:8088`
- PostgreSQL: `localhost:5432`

**Database credentials** (from docker-compose.yml):
- User: `temporal`
- Password: `temporal`
- Database: `temporal`

**Stop services:**
```bash
docker-compose down
```

## Architecture & Key Concepts

### Workflow Model

The credit approval process is implemented as a Temporal workflow:

1. **CreditApprovalWorkflow** (`workflow/`) — Interface defining the workflow contract with signal methods for operators
   - `processCredit()` — Main workflow entry point
   - `approveSignal()`, `rejectSignal()`, `requestMoreDocsSignal()` — Operator signals to modify application state

2. **CreditApprovalWorkflowImpl** — Implements the workflow logic, orchestrating activities and waiting for signals

3. **CreditApprovalActivities** (`activities/`) — Individual work steps (e.g., credit score check, income verification)
   - `CreditApprovalActivitiesImpl` — Concrete implementations with business logic

### Request Flow

1. **Client submits application** → `CreditApplicationController.submitApplication()` → REST endpoint `/application`
2. **Backend persists and starts workflow** → `CreditApplicationService.submitApplication()` → `CreditWorkflowStarter.startWorkflow()`
3. **Workflow runs** → Activities execute in sequence, then workflow waits for operator signal
4. **Operator acts** → `OperatorController` sends signal → Workflow resumes based on signal type
5. **Status polling** → `ClientStatus` frontend component queries `StatusController.getStatus()`

### Data Model

**CreditApplication** entity tracks application state:
- Fields: `id`, `name`, `documentId`, `email`, `loanAmount`, `loanDuration`, `monthlyIncome`, `status`, `creditScore`, `rejectionReason`, timestamps
- Status enum: `PENDING`, `APPROVED`, `REJECTED`, `REQUEST_MORE_DOCS`, `COMPLETED`

### Key Files by Purpose

**Backend:**
- Controllers: `CreditApplicationController`, `OperatorController`, `StatusController` — HTTP endpoints
- Service: `CreditApplicationService` — Application business logic
- Repository: `CreditApplicationRepository` — JPA data access
- Config: `TemporalConfig` — Worker and workflow registration
- Starter: `CreditWorkflowStarter` — Initiates workflow instances

**Frontend:**
- Pages: `ClientApply` (form), `ClientStatus` (polling), `OperatorDashboard` (signal management)
- Services: `api.ts` — Axios client for backend communication

## Configuration

**Backend** (`application.properties`):
- Server port: 9191
- Database: PostgreSQL on localhost:5432, user/pass: temporal/temporal
- Temporal Server: Defaults to localhost:7233 (via WorkflowServiceStubs.newInstance())
- Logging level: INFO for `com.bancor` package
- Swagger: `/swagger-ui.html`, `/api-docs`

**Frontend** (`vite.config.ts`):
- Dev server port: 5173
- React plugin enabled

**Temporal Server** (docker-compose.yml):
- Version: 1.21.5
- Queue: `CREDIT_APPROVAL_QUEUE`
- UI port: 8088

## Testing Strategy

For the backend:
- Unit tests use Spring Boot Test framework (see `spring-boot-starter-test` in pom.xml)
- Run tests with `mvn test`
- Test files should be in `src/test/java` matching package structure

## Common Development Tasks

**Check if Temporal server is running:**
```bash
docker ps | grep temporal
```

**View Temporal UI (running workflows):**
Navigate to `http://localhost:8088` after starting docker-compose.

**Check database schema:**
```bash
psql -h localhost -U temporal -d temporal
# \dt — list tables
# \d [table_name] — describe table
```

**Clear application state (restart fresh):**
```bash
docker-compose down
docker volume prune  # optional: remove PostgreSQL data
docker-compose up
```

**Test an API endpoint:**
Use Swagger UI at `http://localhost:9191/swagger-ui.html` or curl:
```bash
curl -X POST http://localhost:9191/application \
  -H "Content-Type: application/json" \
  -d '{"name":"John Doe","documentId":"123","email":"john@example.com","loanAmount":50000,"loanDuration":24,"monthlyIncome":5000}'
```

## Notes for Future Development

- **Temporal knowledge**: Workflows are long-lived; activities are retryable tasks. Signals allow external communication with running workflows.
- **Spring Boot integration**: TemporalConfig registers the worker at application startup via `@PostConstruct`.
- **Database migrations**: Using Hibernate auto-update (`spring.jpa.hibernate.ddl-auto=update`). For production, consider Flyway or Liquibase.
- **Error handling**: Activities should be idempotent and handle transient failures (Temporal will retry).
- **Frontend routing**: Uses React Router with three main pages—see `App.tsx` for route structure.
