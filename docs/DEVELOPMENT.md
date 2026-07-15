# 🔧 Development Guide

## Local Development Setup

### Environment Variables

Create `.env` file in project root (optional, Docker Compose has defaults):

```bash
# Database
DB_USER=temporal
DB_PASSWORD=temporal
DB_NAME=temporal

# Temporal
TEMPORAL_ADDRESS=localhost:7233

# Backend
BACKEND_PORT=9191

# Frontend
FRONTEND_PORT=5173
```

### IDE Setup (IntelliJ IDEA)

1. Open project root as project
2. Mark `backend/src/main/java` as "Sources Root"
3. Mark `backend/src/test/java` as "Test Sources Root"
4. Install Lombok plugin: Settings → Plugins → Search "Lombok" → Install
5. Enable annotation processing: Settings → Build → Annotation Processors → Enable

### IDE Setup (VS Code)

1. Install extensions:
   - Extension Pack for Java (Microsoft)
   - Debugger for Java (Microsoft)
   - Project Manager for Java (Microsoft)
   - REST Client (Huachao Mao)

2. Backend debugging: Press F5 in Java file, select "Java"

3. Frontend: Install "ES7+ React/Redux/React-Native snippets" (dsznajder.es7-react-js-snippets)

---

## Building & Testing

### Backend Build

```bash
cd backend

# Clean and build
mvn clean install

# Skip tests
mvn clean install -DskipTests

# Run tests
mvn test

# Run specific test
mvn test -Dtest=CreditApplicationServiceTest

# Run with debug output
mvn clean install -X
```

### Frontend Build

```bash
cd frontend

# Install dependencies
npm install

# Development server (hot reload)
npm run dev

# Production build
npm run build

# Preview production build locally
npm run preview

# Check for TypeScript errors
npm run type-check  # (if configured)
```

### Docker Build

```bash
# Rebuild containers without cache
docker-compose build --no-cache

# Stop and remove all
docker-compose down

# View logs from all services
docker-compose logs -f

# View logs from specific service
docker-compose logs -f temporal
docker-compose logs -f postgres
```

---

## Database Schema

### Tables Created Automatically (JPA)

The `CreditApplication` entity auto-creates table via Hibernate:

```sql
-- Created automatically by Spring Boot
CREATE TABLE credit_applications (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    document_id VARCHAR(255) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL,
    loan_amount NUMERIC(19,2) NOT NULL,
    loan_duration INT NOT NULL,
    monthly_income NUMERIC(19,2) NOT NULL,
    credit_score INT NOT NULL,
    risk_level VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    approved_at TIMESTAMP,
    rejection_reason TEXT,
    disbursement_amount NUMERIC(19,2),
    fund_reserved_at TIMESTAMP
);
```

### Manual Queries

```bash
# Connect to PostgreSQL in Docker
docker exec -it temporal2-postgres-1 psql -U temporal -d temporal

# List tables
\dt

# Describe table
\d credit_applications

# Query applications
SELECT id, name, status, credit_score FROM credit_applications;

# Count by status
SELECT status, COUNT(*) FROM credit_applications GROUP BY status;

# Find pending applications
SELECT id, name, email FROM credit_applications WHERE status = 'PENDING';

# Reset all (WARNING: destructive)
DROP TABLE IF EXISTS credit_applications;
TRUNCATE temporal_namespace;
```

---

## Temporal Concepts Deep Dive

### Task Queue: CREDIT_APPROVAL_QUEUE

All workflows and activities register to the same queue. To change:

**In `backend/src/main/java/com/bancor/config/TemporalConfig.java`:**
```java
Worker worker = factory.newWorker("CREDIT_APPROVAL_QUEUE");  // ← Change here
```

**In `backend/src/main/java/com/bancor/starter/CreditWorkflowStarter.java`:**
```java
.setTaskQueue("CREDIT_APPROVAL_QUEUE")  // ← And here
```

### Workflow State

- **Deterministic**: Must produce same result given same input
- **Idempotent activities**: Can retry without side-effect duplication
- **Mutable**: Can change non-activity code between workflow versions

Current workflow lifecycle:

```
START → validate → consult → calculate → pre-approve → WAIT(signal) 
  → (approve) → disburse → END ✅
  → (reject) → reject & compensate → END ❌
  → (timeout) → auto-cancel & compensate → END ⏳
```

### Activity Retries

Configured in `CreditApprovalWorkflowImpl.java`:

```java
ActivityOptions.newBuilder()
    .setRetryOptions(RetryOptions.newBuilder()
        .setMaximumAttempts(3)  // Retry up to 3 times
        .build())
    .setStartToCloseTimeout(Duration.ofSeconds(10))  // 10s per attempt
    .build()
```

To make activities not retry:
```java
.setRetryOptions(RetryOptions.newBuilder()
    .setMaximumAttempts(1)  // No retries
    .build())
```

### Signals

Three signals can be sent to a running workflow:

1. **approveSignal()** - No parameters
   - Called by: Operator Dashboard
   - Effect: Sets `approveSignalReceived = "APPROVED"`
   - Workflow continues to `activities.disburseMoney()`

2. **rejectSignal(String reason)** - Takes rejection reason
   - Called by: Operator Dashboard with reason text
   - Effect: Sets `rejectReason = reason`
   - Workflow executes compensation

3. **requestMoreDocsSignal()** - No parameters
   - Called by: Operator Dashboard
   - Effect: Sets `requestMoreDocs = true`
   - Workflow waits again

### Saga Pattern in This App

```java
Saga saga = new Saga(options);

try {
    activities.preApproveAndBlockFunds(application);
    saga.addCompensation(() -> activities.invalidateFundReservation(application));
    
    // Other activities...
    
    // If any later activity fails, compensate runs in reverse
} catch (Exception e) {
    saga.compensate();  // Rollback in reverse order
}
```

---

## Common Development Tasks

### Add a New Signal

1. **Add method to interface** (`CreditApprovalWorkflow.java`):
```java
@SignalMethod
void customSignal(String data);
```

2. **Implement in workflow** (`CreditApprovalWorkflowImpl.java`):
```java
private String customData = null;

@SignalMethod
public void customSignal(String data) {
    log.info("📩 Custom signal: {}", data);
    customData = data;
}
```

3. **Handle in workflow logic**:
```java
if (customData != null) {
    // Do something
}
```

4. **Add to starter** (`CreditWorkflowStarter.java`):
```java
public void sendCustomSignal(String applicationId, String data) {
    WorkflowClient client = WorkflowClient.newInstance(serviceStubs);
    CreditApprovalWorkflow workflow = client.newWorkflowStub(
        CreditApprovalWorkflow.class, 
        "credit_" + applicationId
    );
    workflow.customSignal(data);
}
```

5. **Add endpoint** (`OperatorController.java`):
```java
@PostMapping("/custom/{applicationId}")
public ResponseEntity<String> sendCustom(@PathVariable String applicationId, @RequestParam String data) {
    workflowStarter.sendCustomSignal(applicationId, data);
    return ResponseEntity.ok("Custom signal sent");
}
```

### Add a New Activity

1. **Add method to interface** (`CreditApprovalActivities.java`):
```java
void newActivity(String param);
```

2. **Implement** (`CreditApprovalActivitiesImpl.java`):
```java
@Override
public void newActivity(String param) {
    log.info("Executing new activity with: {}", param);
    // Your logic here
}
```

3. **Call from workflow** (`CreditApprovalWorkflowImpl.java`):
```java
activities.newActivity("value");
saga.addCompensation(() -> activities.compensateNewActivity());
```

### Modify Timeout Duration

In `CreditApprovalWorkflowImpl.java`, change:
```java
boolean operatorDecided = Workflow.await(
    Duration.ofHours(48),  // ← Change this
    () -> approveSignalReceived != null || rejectReason != null
);
```

For testing, use shorter timeout:
```java
Duration.ofSeconds(30)  // 30 seconds instead of 48 hours
```

### Modify Credit Score Calculation

In `CreditApprovalActivitiesImpl.java`:
```java
public Integer calculateScore(BigDecimal income, BigDecimal amount, String riskLevel) {
    int baseScore = 650;
    
    // Modify logic here
    if ("LOW".equals(riskLevel)) {
        baseScore += 200;  // Changed from 150
    }
    
    // ... rest of logic
    
    return finalScore;
}
```

---

## Debugging

### Enable Debug Logging

In `backend/src/main/resources/application.properties`:
```properties
# Debug application logs
logging.level.com.bancor=DEBUG

# Debug Temporal SDK
logging.level.io.temporal=DEBUG

# Debug Spring
logging.level.org.springframework=DEBUG
```

Then restart backend:
```bash
mvn spring-boot:run
```

### Debug in IDE

**IntelliJ IDEA:**
1. Click line number to set breakpoint
2. Run → Debug 'SpringTemporalApplication'
3. App pauses at breakpoint
4. Use Variables pane to inspect state

**VS Code:**
1. Click line number to set breakpoint
2. Run → Start Debugging (or F5)
3. Select "Java"
4. App pauses at breakpoint

### Inspect Temporal Events

In Temporal UI:
1. Go to http://localhost:8088
2. Search workflow: `credit_<id>`
3. Click "Workflow Details"
4. Select "Events" tab
5. See: WorkflowExecutionStarted → ActivityTaskScheduled → ActivityTaskCompleted → ...

### Check Network Requests (Frontend)

Browser DevTools:
1. Open http://localhost:5173
2. Press F12 → Network tab
3. Perform action (apply, check status, etc.)
4. See requests to:
   - POST `/api/credit/apply`
   - GET `/api/status/<id>`
   - POST `/api/operator/approve/<id>`

---

## Performance Tips

### Backend
- **Connection pooling**: Spring uses HikariCP by default (good)
- **Activity parallelism**: Max is CPU cores - 2
- **DB indexes**: Add on `documentId` and `status` for queries

### Frontend
- **Code splitting**: Vite auto-splits by route
- **Lazy loading**: Use `React.lazy()` for heavy components
- **Polling interval**: Currently 2s, adjust for your needs

---

## Testing Strategies

### Unit Test Example

```java
@SpringBootTest
class CreditApplicationServiceTest {
    
    @Autowired
    private CreditApplicationService service;
    
    @Test
    void testSubmitApplication() {
        CreditApplicationRequest req = new CreditApplicationRequest(
            "John", "123", "john@example.com", 
            BigDecimal.valueOf(50000), 12, BigDecimal.valueOf(5000)
        );
        
        ApprovalResponse response = service.submitApplication(req);
        
        assertNotNull(response.getId());
        assertEquals("PENDING", response.getStatus());
    }
}
```

### Integration Test

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CreditApplicationControllerTest {
    
    @Autowired
    private TestRestTemplate restTemplate;
    
    @Test
    void testApplyEndpoint() {
        CreditApplicationRequest req = new CreditApplicationRequest(...);
        
        ResponseEntity<ApprovalResponse> response = restTemplate.postForEntity(
            "/api/credit/apply", 
            req, 
            ApprovalResponse.class
        );
        
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody().getId());
    }
}
```

### Frontend Test Example

```javascript
// Using Vitest + Testing Library
import { render, screen } from '@testing-library/react'
import ClientApply from './ClientApply'

test('renders apply form', () => {
  render(<ClientApply />)
  expect(screen.getByText(/Apply for Credit/i)).toBeInTheDocument()
})
```

---

## Deployment Checklist

### Before Pushing to Production

- [ ] All tests pass (`mvn test`)
- [ ] No sensitive data in logs
- [ ] Database credentials from env vars
- [ ] CORS whitelist set to specific domains
- [ ] Error handling for all APIs
- [ ] Temporal in high-availability mode
- [ ] PostgreSQL with backups
- [ ] Frontend built optimized (`npm run build`)
- [ ] Swagger docs hidden in production

### Production Environment Variables

```bash
# Backend
SPRING_DATASOURCE_URL=jdbc:postgresql://prod-db-host:5432/credit_prod
SPRING_DATASOURCE_USERNAME=***
SPRING_DATASOURCE_PASSWORD=***
TEMPORAL_ADDRESS=prod-temporal-host:7233
SERVER_PORT=9191

# Frontend
VITE_API_BASE_URL=https://api.yourdomain.com
```

---

## Useful Commands Reference

```bash
# Backend
cd backend
mvn clean install
mvn spring-boot:run
mvn test
mvn test -Dtest=ClassName

# Frontend
cd frontend
npm install
npm run dev
npm run build
npm run preview

# Docker
docker-compose up -d
docker-compose down
docker-compose logs -f
docker exec -it temporal2-postgres-1 psql -U temporal -d temporal

# Database
docker exec -it temporal2-postgres-1 psql -U temporal -d temporal -c "SELECT * FROM credit_applications;"

# Git
git add .
git commit -m "Your message"
git push origin main
```

---

## Getting Help

1. **Check Temporal Docs**: https://docs.temporal.io
2. **Check Spring Boot Docs**: https://spring.io/projects/spring-boot
3. **Check React Docs**: https://react.dev
4. **Search issues**: GitHub issues in this repo
5. **Debug with Temporal UI**: http://localhost:8088

---

**Happy coding! 🚀**
