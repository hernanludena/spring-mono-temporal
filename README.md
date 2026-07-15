# 💳 Credit Approval Workflow System

A distributed credit approval application built with **Temporal**, **Spring Boot**, and **React**. Demonstrates enterprise-grade workflow orchestration with saga compensation patterns, signals for inter-process communication, and 48-hour approval windows.

## 🚀 Quick Start

### Prerequisites
- Java 21+
- Node.js 18+
- Maven 3.6+
- Docker & Docker Compose

### Setup & Run (using Make)

```bash
# Navigate to project
cd /home/hludena/temporal2

# First time: install dependencies
make install

# Terminal 1: Start infrastructure
make infra-up

# Terminal 2: Start backend
make dev-api
# Backend runs on http://localhost:9191

# Terminal 3: Start frontend
make dev-web
# Frontend runs on http://localhost:5173
```

**Or manually:**

```bash
# Terminal 1
docker-compose up -d

# Terminal 2
cd apps/api
mvn clean install
mvn spring-boot:run

# Terminal 3
cd apps/web
npm install
npm run dev
```

**Verify everything is running:**
- Frontend: http://localhost:5173
- Backend API: http://localhost:9191/swagger-ui.html
- Temporal UI: http://localhost:8088

---

## 📋 Overview

This system simulates a credit approval workflow where:
1. **Clients** submit loan applications via a React form
2. **Temporal** orchestrates a 6-step workflow with saga compensation
3. **Operators** approve/reject applications within 48 hours via dashboard
4. **System** auto-approves or cancels after timeout
5. **Monitoring** via Temporal UI and REST APIs

### Key Features
- ✅ **3 Signals**: Approve, Reject, Request More Documents
- ✅ **Saga Pattern**: Automatic compensation on failures
- ✅ **48-Hour Timeout**: Auto-cancel if no operator action
- ✅ **Polling UI**: Real-time status updates without WebSockets
- ✅ **Full Audit Trail**: Temporal UI tracks all workflow events
- ✅ **PostgreSQL Persistence**: Application state backed by database

---

## 🏗️ Architecture

### Workflow Steps

```
1. Validate Identity
   ↓
2. Consult Credit Bureau (mock)
   ↓
3. Calculate Credit Score (300-850)
   ↓
4. Pre-Approve & Block Funds
   ↓
5. Wait for Operator Signal (48h timeout)
   ├─→ Approve Signal → Disburse Money → ✅ DISBURSED
   ├─→ Reject Signal → Reject & Compensate → ❌ REJECTED
   ├─→ Request Docs Signal → [Notify] → Wait Again
   └─→ Timeout → Auto-Cancel → ⏳ CANCELLED

Compensation (on failure):
   - Annul Pre-Approval
   - Invalidate Fund Reservation
```

### Signals (Inter-Process Communication)

| Signal | Sender | Effect |
|--------|--------|--------|
| `approveSignal()` | Operator | Approve & disburse funds |
| `rejectSignal(reason)` | Operator | Reject with explanation |
| `requestMoreDocsSignal()` | Operator | Request additional docs, wait again |

### Activities (7 simulated)

1. **validateIdentity** - Check required fields
2. **consultBureau** - Mock risk assessment (LOW/MEDIUM/HIGH)
3. **calculateScore** - Compute credit score based on income & risk
4. **preApproveAndBlockFunds** - Reserve funds, set status PENDING
5. **disburseMoney** - Transfer funds, set status DISBURSED
6. **rejectApplication** - Mark as REJECTED with reason
7. **invalidateFundReservation** - Release reserved funds

---

## 📁 Project Structure (Monorepo)

```
temporal2/                                      # Single monorepo root
├── package.json                                # Root npm scripts
├── Makefile                                    # Development commands
├── docker-compose.yml                          # Temporal + PostgreSQL
├── README.md / CLAUDE.md / DEVELOPMENT.md
│
├── apps/api/                                   # Backend: Java 21 + Spring Boot + Temporal
│   ├── pom.xml                                 # Maven dependencies
│   ├── src/main/java/com/bancor/
│   │   ├── SpringTemporalApplication.java      # Spring Boot entry
│   │   ├── config/
│   │   │   └── TemporalConfig.java            # Worker factory, task queue
│   │   ├── workflow/
│   │   │   ├── CreditApprovalWorkflow.java    # @WorkflowInterface (3 signals)
│   │   │   └── CreditApprovalWorkflowImpl.java # Saga + await 48h + compensation
│   │   ├── activities/
│   │   │   ├── CreditApprovalActivities.java      # @ActivityInterface
│   │   │   └── CreditApprovalActivitiesImpl.java   # Simulated implementations
│   │   ├── starter/
│   │   │   └── CreditWorkflowStarter.java    # Start workflows, send signals
│   │   ├── controller/
│   │   │   ├── CreditApplicationController.java   # POST /api/credit/apply
│   │   │   ├── OperatorController.java           # POST /api/operator/{approve|reject|request-docs}
│   │   │   └── StatusController.java             # GET /api/status/:id
│   │   ├── service/
│   │   │   └── CreditApplicationService.java  # Business logic
│   │   ├── dto/
│   │   │   ├── CreditApplicationRequest.java
│   │   │   ├── ApprovalResponse.java
│   │   │   └── StatusDto.java
│   │   ├── entity/
│   │   │   └── CreditApplication.java        # JPA entity
│   │   └── repository/
│   │       └── CreditApplicationRepository.java
│   └── src/main/resources/
│       └── application.properties
│
├── apps/web/                                   # Frontend: React + Vite + TypeScript
│   ├── package.json
│   ├── vite.config.ts
│   ├── index.html
│   ├── src/
│   │   ├── main.tsx
│   │   ├── App.tsx
│   │   ├── index.css
│   │   ├── pages/
│   │   │   ├── ClientApply.tsx         # Form: name, id, email, amount, duration, income
│   │   │   ├── ClientStatus.tsx        # Polling: status badge + credit score
│   │   │   └── OperatorDashboard.tsx   # List + detail + approve/reject/request-docs
│   │   ├── components/
│   │   └── services/
│   │       └── api.ts                  # Axios client to http://localhost:9191/api
```

---

## 🔌 API Endpoints

### Client Endpoints

**Apply for Credit**
```
POST /api/credit/apply
Content-Type: application/json

{
  "name": "John Doe",
  "documentId": "12345678",
  "email": "john@example.com",
  "loanAmount": 50000.00,
  "loanDuration": 12,
  "monthlyIncome": 5000.00
}

Response: { "id": "uuid", "status": "PENDING", "message": "..." }
```

**Get Application Details**
```
GET /api/credit/{applicationId}

Response: 
{
  "id": "uuid",
  "name": "John Doe",
  "status": "PENDING",
  "creditScore": 650,
  "riskLevel": "MEDIUM",
  ...
}
```

### Polling Endpoint (Frontend)

**Check Status**
```
GET /api/status/{applicationId}

Response:
{
  "id": "uuid",
  "status": "PENDING",
  "creditScore": 650,
  "rejectionReason": null,
  "statusUpdatedAt": "2026-07-15T10:30:00"
}
```

**Status Values:** `PENDING`, `APPROVED`, `DISBURSED`, `REJECTED`, `CANCELLED`

### Operator Endpoints (Bearer Token)

**Approve Application**
```
POST /api/operator/approve/{applicationId}
```

**Reject Application**
```
POST /api/operator/reject/{applicationId}?reason=High%20debt%20ratio

Response: "❌ Application rejected: High debt ratio"
```

**Request More Documents**
```
POST /api/operator/request-docs/{applicationId}
```

---

## 🎯 Workflow Example

### Happy Path: Submit → Approve → Disburse

1. **Client opens app, fills form**
   ```
   Name: Alice Smith
   Document: 98765432
   Email: alice@example.com
   Loan Amount: $100,000
   Duration: 24 months
   Income: $8,000/month
   ```

2. **Submit Application**
   - Returns: `{ "id": "a1b2c3d4", "status": "PENDING" }`
   - Workflow starts on Temporal

3. **Workflow executes (backend)**
   - ✅ Validate identity
   - 📋 Consult bureau → Risk: MEDIUM
   - 🧮 Calculate score → 720
   - 💾 Pre-approve & block $100k
   - ⏳ Wait for signal (48 hours)

4. **Operator Dashboard**
   - Navigate to `/operator`
   - Search for `a1b2c3d4`
   - See: Alice Smith, $100k, Score 720
   - Click **✅ Approve**

5. **Workflow completes**
   - 💰 Disburse money
   - Status: `DISBURSED`

6. **Client checks status**
   - Navigate to `/status`
   - Paste ID: `a1b2c3d4`
   - See: ✅ **DISBURSED** | Score: 720

### Rejection Path

1. Same apply & workflow
2. Operator clicks **❌ Reject** with reason: "High debt ratio"
3. Activities execute compensation:
   - Cancel pre-approval
   - Invalidate fund reservation
4. Status: `REJECTED` + reason stored

### Timeout Path

1. Same apply & workflow
2. Operator does nothing for 48 hours
3. Workflow auto-cancels
4. Status: `CANCELLED`

---

## 🧪 Testing

### Manual Test Flow

1. **Open frontend**: http://localhost:5173
2. **Click "Apply for Credit"** tab
3. **Fill form** (use realistic data)
4. **Note the application ID** from response
5. **Check Temporal UI** at http://localhost:8088
   - Find workflow: `credit_<applicationId>`
   - Watch activities execute
6. **Open Operator Dashboard** in new tab
7. **Search for application ID**
8. **Click Approve/Reject/Request-Docs**
9. **Check Status** tab with same ID
   - Should update within 2 seconds (polling)
10. **Observe Temporal UI** for signal processing

### Test Cases

| Case | Input | Expected |
|------|-------|----------|
| Valid application | All fields filled | PENDING status, workflow starts |
| Invalid email | Missing/bad email | Validation error |
| Low income | Income < loan/duration | Lower credit score |
| High risk | High debt ratio | Score decreases |
| Operator approve | Submit → Approve | Status → APPROVED → DISBURSED |
| Operator reject | Submit → Reject | Status → REJECTED + reason |
| Timeout | Submit → Wait 48h | Status → CANCELLED |
| Request docs | Submit → Request-Docs | Workflow waits again |

---

## 🛠️ Development

### Using Make (Recommended)

```bash
make install                # Install all dependencies
make dev-api               # Start backend only
make dev-web               # Start frontend only
make infra-up              # Start Docker infrastructure
make infra-down            # Stop Docker
make build                 # Production build for all
make test                  # Run backend tests
make clean                 # Clean build artifacts
make help                  # Show all commands
```

### Manual Build

**Backend:**
```bash
cd apps/api
mvn clean install
mvn spring-boot:run
```

**Frontend:**
```bash
cd apps/web
npm install
npm run dev     # Dev server with hot reload
npm run build   # Production build
```

### Database Setup

PostgreSQL runs in Docker. To inspect:
```bash
docker exec -it temporal2-postgres-1 psql -U temporal -d temporal

# List tables
\dt

# Query credit applications
SELECT id, name, status, credit_score FROM credit_applications;
```

### View Logs

**All infrastructure:**
```bash
make infra-logs          # Watch all Docker logs
# OR
docker-compose logs -f
```

**Backend:**
When running `mvn spring-boot:run`, logs print to terminal

**Temporal:**
```bash
docker-compose logs -f temporal
```

### Rebuild Containers
```bash
# Stop all
make infra-down
# OR
docker-compose down

# Stop and remove volumes (fresh DB)
make infra-reset
# OR
docker-compose down -v
docker-compose up -d
```

---

## 📊 Monitoring

### Temporal UI (http://localhost:8088)

- **Workflows**: Search by ID (e.g., `credit_a1b2c3d4`)
- **Timeline**: See activity execution order
- **Signals**: View all signals sent to workflow
- **Errors**: Catch any activity failures
- **Events**: Full audit trail

### Swagger API Docs (http://localhost:9191/swagger-ui.html)

- **Try it out**: Execute endpoints directly from browser
- **Request/Response**: See data structure

### Database Query

```bash
# Active applications
SELECT id, name, status FROM credit_applications WHERE status = 'PENDING';

# Approved applications
SELECT id, name, disbursement_amount FROM credit_applications WHERE status = 'DISBURSED';
```

---

## 🔧 Troubleshooting

### "Connection refused: 7233"
**Issue**: Temporal service not running  
**Fix**: 
```bash
docker-compose up -d
docker-compose ps  # Verify all services are up
```

### "PostgreSQL connection failed"
**Issue**: DB not initialized  
**Fix**:
```bash
docker-compose down -v
docker-compose up -d
# Wait 30 seconds for DB init
```

### Frontend can't reach backend
**Issue**: CORS or port mismatch  
**Fix**: Verify backend runs on `:9191` and API base URL in `frontend/src/services/api.ts` is `http://localhost:9191/api`

### "No such file or directory: pom.xml"
**Issue**: Wrong directory  
**Fix**: `cd backend` before `mvn` commands

### Application ID not found
**Issue**: ID entered wrong or workflow hasn't persisted yet  
**Fix**: Wait 2-3 seconds after submit, refresh status page

---

## 🔐 Security Notes

- **No authentication** in MVP (Bearer tokens are stubbed)
- **CORS enabled** for all origins (for MVP only)
- **PostgreSQL** runs with default credentials (change in production)
- **Temporal** has no auth (should use mTLS in production)

For production:
- Add Spring Security with JWT
- Enable Temporal mTLS
- Use RLS for PostgreSQL
- Hide API keys and credentials

---

## 📚 Key Concepts

### Temporal Workflow
- Deterministic business logic
- Runs on Temporal servers
- Survives process crashes via event sourcing
- In this app: Validates → Consults → Calculates → Waits for signal

### Activities
- Execute side effects (DB updates, external APIs)
- Can be retried
- Can timeout
- In this app: All 7 are simulated (logs only)

### Signals
- Send data into running workflows
- Non-blocking
- In this app: 3 signals (approve, reject, request-docs)

### Saga Pattern
- Distributed transactions with compensation
- On failure: execute rollbacks in reverse order
- In this app: If workflow fails, cancel pre-approval + release funds

### Workflow.await()
- Block workflow for signal or timeout
- In this app: Wait 48 hours for operator signal

---

## 📦 Dependencies

**Backend:**
- Spring Boot 3.5.4
- Temporal SDK 1.22.2
- PostgreSQL Driver 42.7.1
- Lombok (annotations)
- SpringDoc OpenAPI (Swagger)

**Frontend:**
- React 18.2.0
- Vite 5.0.0
- Axios 1.6.0
- React Router 6.17.0

---

## 🚦 Status Codes

| Status | Meaning |
|--------|---------|
| `PENDING` | Workflow running, waiting for operator |
| `APPROVED` | Operator approved, funds disbursed |
| `DISBURSED` | Money transferred to client |
| `REJECTED` | Operator rejected with reason |
| `CANCELLED` | Auto-cancelled after 48h timeout |

---

## 📞 Support & Next Steps

### Extend the System

1. **Add real API integrations**: Replace activity simulations with real bureau API calls
2. **Add authentication**: Implement JWT with Spring Security
3. **Add documents upload**: S3 or local file storage
4. **Add email notifications**: Send updates to applicants
5. **Add analytics**: Dashboard showing approval rates, times, etc.

### Deploy to Production

1. **Use managed Temporal** (Temporal Cloud) or self-hosted Kubernetes
2. **Use managed PostgreSQL** (RDS, Cloud SQL, etc.)
3. **Deploy frontend to CDN** (Vercel, Netlify, CloudFlare)
4. **Deploy backend to container** (Docker, Kubernetes, App Engine)

---

## 📝 License

MIT

---

**Built with ❤️ using Temporal, Spring Boot, and React**
