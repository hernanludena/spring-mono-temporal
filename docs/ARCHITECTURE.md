# Arquitectura — Credit Approval Workflow System

Sistema de aprobación de créditos con orquestación distribuida, patrón Saga y señales para decisión humana.

---

## Stack tecnológico

| Capa | Tecnología | Versión | Rol |
|------|------------|---------|-----|
| Frontend | React + Vite + TypeScript | React 18, Vite 5 | UI cliente y operador |
| API | Spring Boot | 3.5.4 | REST, JPA, integración Temporal |
| Workflow | Temporal SDK | 1.22.2 | Orquestación durable |
| Base de datos | PostgreSQL | 13 | Persistencia de solicitudes |
| Infra local | Docker Compose | — | Temporal Server + UI + Postgres |
| Build backend | Maven + Java | Java 21 | Compilación y empaquetado |
| API docs | SpringDoc OpenAPI | 2.0.4 | Swagger UI |

### Puertos

| Servicio | Puerto | URL |
|----------|--------|-----|
| Frontend | 5173 | http://localhost:5173 |
| API REST | 9191 | http://localhost:9191 |
| Swagger | 9191 | http://localhost:9191/swagger-ui.html |
| Temporal gRPC | 7233 | localhost:7233 |
| Temporal UI | 8088 | http://localhost:8088 |
| PostgreSQL | 5432 | localhost:5432 |

---

## Vista de componentes

```mermaid
flowchart TB
    subgraph Cliente["Cliente / Operador (Browser)"]
        FE["React SPA<br/>:5173"]
    end

    subgraph Backend["Spring Boot API :9191"]
        CTRL["Controllers<br/>Credit · Operator · Status"]
        SVC["CreditApplicationService"]
        STARTER["CreditWorkflowStarter"]
        WF_IMPL["CreditApprovalWorkflowImpl"]
        ACT["CreditApprovalActivitiesImpl"]
        REPO["CreditApplicationRepository"]
        CFG["TemporalConfig<br/>WorkerFactory"]
    end

    subgraph Temporal["Temporal Cluster"]
        TS["Temporal Server<br/>:7233"]
        TUI["Temporal UI<br/>:8088"]
        Q["Task Queue<br/>CREDIT_APPROVAL_QUEUE"]
    end

    subgraph Data["Persistencia"]
        PG[("PostgreSQL :5432<br/>credit_applications")]
    end

    FE -->|REST /api/*| CTRL
    CTRL --> SVC
    CTRL --> STARTER
    SVC --> REPO
    SVC --> STARTER
    STARTER -->|start workflow / signals| TS
    CFG -->|worker poll| Q
    TS --> Q
    Q --> WF_IMPL
    Q --> ACT
    ACT --> REPO
    REPO --> PG
    TUI --> TS
```

---

## Estructura del monorepo

```
spring-mono-temporal/
├── docker-compose.yml          # Temporal + PostgreSQL + Temporal UI
├── Makefile                    # Comandos dev/infra
├── apps/
│   ├── api/                    # Spring Boot + Temporal Worker
│   │   └── src/main/java/com/bancor/
│   │       ├── controller/     # REST endpoints
│   │       ├── service/        # Lógica de negocio
│   │       ├── workflow/       # Workflow + signals
│   │       ├── activities/     # Side effects + persistencia
│   │       ├── starter/        # Cliente Temporal (start/signal)
│   │       └── config/         # Worker Temporal
│   └── web/                    # React + Vite
│       └── src/pages/          # Apply · Status · Operator
├── api-requests/               # HTTP files para pruebas manuales
└── docs/                       # Documentación de arquitectura
```

---

## Flujo end-to-end (happy path)

```mermaid
sequenceDiagram
    autonumber
    actor Cliente
    participant FE as React SPA
    participant API as Spring Boot API
    participant DB as PostgreSQL
    participant TC as Temporal Client
    participant TW as Temporal Worker
    participant WF as CreditApprovalWorkflow
    actor Operador

    Cliente->>FE: Completa formulario crédito
    FE->>API: POST /api/credit/apply
    API->>DB: INSERT credit_applications (PENDING)
    API->>TC: start workflow credit_{id}
    TC-->>TW: Encola tarea en CREDIT_APPROVAL_QUEUE
    API-->>FE: { id, status: PENDING }

    TW->>WF: processCredit(request)
    WF->>WF: validateIdentity
    WF->>DB: consultBureau → actualiza riskLevel
    WF->>DB: calculateScore → actualiza creditScore
    WF->>DB: preApproveAndBlockFunds (PENDING)
    WF->>WF: await signal (timeout 48h)

    Cliente->>FE: Consulta estado (polling)
    FE->>API: GET /api/status/{id}
    API->>DB: SELECT
    API-->>FE: { status, creditScore, ... }

    Operador->>FE: Aprueba solicitud
    FE->>API: POST /api/operator/approve/{id}
    API->>TC: approveSignal()
    TC->>WF: Signal approveSignal
    WF->>DB: disburseMoney (DISBURSED)
    WF-->>TW: Workflow completado

    Cliente->>FE: Polling status
    FE->>API: GET /api/status/{id}
    API-->>FE: { status: DISBURSED }
```

---

## Workflow interno (6 pasos + Saga)

```mermaid
flowchart TD
    START([Inicio workflow]) --> V[1. validateIdentity]
    V --> B[2. consultBureau]
    B --> S[3. calculateScore]
    S --> P[4. preApproveAndBlockFunds]
    P --> W{5. await signal<br/>máx 48 horas}

    W -->|approveSignal| D[6a. disburseMoney]
    D --> OK([DISBURSED])

    W -->|rejectSignal| R[6b. rejectApplication]
    R --> COMP1[Saga compensate]
    COMP1 --> REJ([REJECTED])

    W -->|requestMoreDocsSignal| W

    W -->|timeout| C[6c. invalidateFundReservation]
    C --> COMP2[Saga compensate]
    COMP2 --> CAN([CANCELLED])

    V -.->|error| SAGA[Saga compensate]
    B -.->|error| SAGA
    S -.->|error| SAGA
    P -.->|error| SAGA
    SAGA --> CAN

    style OK fill:#d4edda
    style REJ fill:#f8d7da
    style CAN fill:#fff3cd
```

### Signals (comunicación inter-proceso)

| Signal | Origen | Efecto |
|--------|--------|--------|
| `approveSignal()` | Operador vía REST | Desembolso → `DISBURSED` |
| `rejectSignal(reason)` | Operador vía REST | Rechazo + compensación Saga → `REJECTED` |
| `requestMoreDocsSignal()` | Operador vía REST | Vuelve a esperar decisión |

### Compensación Saga

Al fallar o rechazar, se ejecuta en orden inverso:

1. `invalidateFundReservation` — libera fondos reservados
2. Solo marca `CANCELLED` si el estado sigue en `PENDING` (no pisa `REJECTED`)

---

## API REST

```mermaid
flowchart LR
    subgraph Cliente
        A1["POST /api/credit/apply"]
        A2["GET /api/credit/{id}"]
        A3["GET /api/status/{id}"]
    end

    subgraph Operador
        O1["POST /api/operator/approve/{id}"]
        O2["POST /api/operator/reject/{id}"]
        O3["POST /api/operator/request-docs/{id}"]
    end

    A1 --> SVC[CreditApplicationService]
    A2 --> SVC
    A3 --> SVC
    O1 --> ST[CreditWorkflowStarter]
    O2 --> ST
    O3 --> ST
    ST --> TW[Temporal Server]
    SVC --> DB[(PostgreSQL)]
```

---

## Estados de la solicitud

```mermaid
stateDiagram-v2
    [*] --> PENDING: POST /credit/apply
    PENDING --> PENDING: preApproveAndBlockFunds
    PENDING --> DISBURSED: approveSignal + disburseMoney
    PENDING --> REJECTED: rejectSignal + rejectApplication
    PENDING --> CANCELLED: timeout 48h
    DISBURSED --> [*]
    REJECTED --> [*]
    CANCELLED --> [*]
```

| Estado | Significado |
|--------|-------------|
| `PENDING` | Workflow activo, esperando operador |
| `DISBURSED` | Aprobado y desembolsado |
| `REJECTED` | Rechazado por operador |
| `CANCELLED` | Auto-cancelado por timeout |

---

## Patrones de diseño

| Patrón | Dónde | Para qué |
|--------|-------|----------|
| **Workflow orchestration** | Temporal `CreditApprovalWorkflow` | Lógica durable que sobrevive reinicios |
| **Activity** | `CreditApprovalActivitiesImpl` | Side effects (DB, bureau mock, score) |
| **Signal** | 3 signals en workflow | Decisión humana sin bloquear API |
| **Saga** | `Saga.compensate()` en workflow | Rollback ante fallo o rechazo |
| **Repository** | Spring Data JPA | Persistencia `credit_applications` |
| **Polling** | `ClientStatus.tsx` | Estado en tiempo casi-real sin WebSockets |

---

## Infraestructura Docker

```mermaid
flowchart LR
    DC[docker-compose.yml] --> PG[postgres:13<br/>:5432]
    DC --> TS[temporalio/auto-setup<br/>:7233]
    DC --> TUI[temporalio/ui<br/>:8088]
    TS --> PG
    TUI --> TS
    API[Spring Boot Worker] -->|gRPC| TS
    API -->|JDBC| PG
```

---

## Decisiones de arquitectura

1. **Monorepo** — frontend y backend en un solo repo para desarrollo local simple.
2. **Temporal embebido en Spring Boot** — el mismo proceso JVM es API + Worker (MVP; en producción separar workers).
3. **PostgreSQL compartido** — Temporal y la app usan la misma instancia Postgres (solo dev).
4. **ID unificado** — `applicationId` viaja del service al workflow para sincronizar DB y Temporal (`credit_{id}`).
5. **Sin WebSockets** — polling cada 2s en frontend; suficiente para demo/MVP.

---

## Referencias rápidas

- Swagger: http://localhost:9191/swagger-ui.html
- Temporal UI: http://localhost:8088
- Requests HTTP de ejemplo: `api-requests/`
