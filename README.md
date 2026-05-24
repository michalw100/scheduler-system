# Scheduler System

Production-style home-assessment project: a small-but-real scheduling platform for triggering predefined tasks on one-time, interval, weekly, and cron schedules.

- **Backend**: Spring Boot 3 / Java 21, Spring Data JPA, Quartz (JDBC JobStore), Flyway, Lombok
- **Frontend**: React 18 + TypeScript (strict), Vite, TanStack Query, React Hook Form + Zod, TailwindCSS, shadcn-style UI primitives
- **DB**: PostgreSQL 16
- **Runtime**: Docker Compose (postgres / backend / nginx-served SPA)

> The full design rationale, package layout, domain model, and tradeoffs live in `[DESIGN.md](./DESIGN.md)`. This README is the operational summary.

---

## 1. Quick start (Docker — recommended)

```bash
cd docker
docker compose up --build
```

Then open:

- Frontend SPA: [http://localhost:8081](http://localhost:8081)
- Backend API:  [http://localhost:8080/api](http://localhost:8080/api)
- Swagger UI:   [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

To stop and wipe data:

```bash
docker compose down -v
```

## 2. Local development (no Docker)

Requirements: Java 21 + Maven, Node 20, a running Postgres (or run only postgres via compose).

Postgres only:

```bash
docker compose -f docker/docker-compose.yml up -d postgres
```

Backend:

```bash
cd backend
mvn spring-boot:run
```

Frontend:

```bash
cd frontend
npm install
npm run dev   # http://localhost:5173, proxies /api to http://localhost:8080
```

## 3. Tests

```bash
cd backend
mvn test
```

The integration test (`ScheduleIntegrationTest`) spins up Postgres via **Testcontainers**, so Docker must be available locally.

---

## 4. Architecture (one-screen overview)

```
React SPA (Vite) ──HTTP──> Spring Boot REST API ──> ScheduleService ──> SchedulingGateway (port)
                                                                                │
                                                                                ▼
                                                                       Quartz (JDBC JobStore)
                                                                                │
                                                                                ▼
                                                                          PostgreSQL
```

- **Controller → Service → Domain → Infrastructure** layering, with Quartz hidden behind `SchedulingGateway`.
- **Plugin tasks**: each `Task` is a Spring `@Component`. The registry exposes their metadata at `GET /api/tasks`, and the frontend uses it to render dynamic parameter fields.
- **One generic Quartz `Job`** (`GenericTaskJob`) is registered for every schedule; it loads the schedule, looks up the task in the registry, runs it, and writes a `schedule_run` row for audit.
- **Restart safety**: schedules are persisted in app DB *and* triggers in Quartz JobStore. On startup, `ScheduleReconciler` checks each enabled schedule has a Quartz trigger and re-creates it if missing — never overwriting, never duplicating.

## 5. Data model

```
schedule        (id UUID PK, name, taskTypeId, type, one/interval/weekly/cron fields,
                 timezone, startAt/endAt, enabled, status, parameters JSONB,
                 createdAt, updatedAt)
schedule_run    (id, scheduleId FK, firedAt, finishedAt, outcome, message)
qrtz_*          (Quartz-managed tables, included in Flyway V2)
```

`parameters` is stored as `jsonb` because the shape is dictated by the selected `TaskDefinition`, not by SQL. See tradeoffs in `DESIGN.md`.

## 6. API overview

Base path: `/api`.


| Method | Path                      | Purpose                            |
| ------ | ------------------------- | ---------------------------------- |
| GET    | `/tasks`                  | List task definitions & parameters |
| GET    | `/schedules`              | List schedules (paged, filterable) |
| GET    | `/schedules/{id}`         | Get one                            |
| POST   | `/schedules`              | Create                             |
| PUT    | `/schedules/{id}`         | Update                             |
| DELETE | `/schedules/{id}`         | Delete + unschedule                |
| POST   | `/schedules/{id}/pause`   | Pause                              |
| POST   | `/schedules/{id}/resume`  | Resume                             |
| POST   | `/schedules/{id}/trigger` | Manually trigger                   |
| GET    | `/schedules/{id}/runs`    | Run history (paged)                |


Error envelope:

```json
{
  "status": 400,
  "code": "VALIDATION_FAILED",
  "message": "Schedule validation failed",
  "timestamp": "2026-05-24T14:00:00Z",
  "errors": [{ "field": "cronExpression", "message": "Invalid cron expression" }]
}
```

### Example: create an interval schedule

```bash
curl -X POST http://localhost:8080/api/schedules \
  -H "Content-Type: application/json" \
  -d '{
    "name": "log every 30s",
    "taskTypeId": "LOG_TASK",
    "type": "INTERVAL",
    "intervalSeconds": 30,
    "timezone": "UTC",
    "enabled": true,
    "parameters": { "message": "hello", "level": "INFO" }
  }'
```

### Predefined tasks


| Task               | Parameters                                                |
| ------------------ | --------------------------------------------------------- |
| `LOG_TASK`         | `message` (required), `level`                             |
| `DUMMY_EMAIL_TASK` | `to` (required), `subject` (required), `body` — logs only |
| `DB_QUERY_TASK`    | `sql` (SELECT only, required), `maxRows`                  |


Adding a new task is one file: implement `Task`, annotate `@Component`. The API and the UI form pick it up automatically.

## 7. Frontend at a glance

- **Feature-based** structure (`features/schedules`, `features/tasks`) — each feature owns its API client, hooks, components, pages, and Zod schema.
- **TanStack Query** for all server state. No global client store.
- **React Hook Form + Zod** — a single `buildScheduleSchema(taskDef?)` derives parameter validation from `TaskDefinition` at runtime, so dynamic fields are first-class.
- **Optimistic delete** with rollback on error.
- **Cron field** shows a human-readable description via `cronstrue`.

## 8. Assumptions

- **No authentication.** Intentionally out of scope for the assessment — flagged as a future improvement. The whole `/api` is open.
- **Single-instance Quartz.** The schema is already cluster-ready (`JobStoreTX`); flipping `isClustered=true` plus a stable `instanceId` is all that's needed.
- **Timezone semantics.** `Instant` is stored in UTC. `timezone` on the schedule is used by Quartz when computing the next fire time for `WEEKLY` and `CRON` triggers — the cron expression is interpreted in that zone. For `INTERVAL` and `ONE_TIME`, the timezone field is informational only (intervals are duration-based and one-time is an absolute UTC instant).
- **`WEEKLY` day codes** are 3-letter (`MON,WED,FRI`). The backend accepts both abbreviations and full names defensively.
- **`DUMMY_EMAIL_TASK` does not actually send mail.** It logs the simulated send. Replacing it with a real `JavaMailSender`-backed task is a single-file addition.
- **`DB_QUERY_TASK` allows `SELECT` only** to avoid being a foot-gun.

## 9. Tradeoffs


| Decision          | Chosen                        | Alternative            | Why                                                           |
| ----------------- | ----------------------------- | ---------------------- | ------------------------------------------------------------- |
| Parameter storage | `jsonb` column                | normalized side table  | Shape varies per task, no per-key queries needed.             |
| Quartz job class  | One generic                   | Per-task class         | Plugins stay decoupled from Quartz APIs.                      |
| Restart strategy  | Reconcile against JobStore    | Re-schedule everything | Avoids duplicate triggers; JobStore is the source of truth.   |
| Frontend state    | TanStack Query only           | Redux/Zustand          | Server-state-heavy; no need for global client state.          |
| UI library        | shadcn-style (own components) | MUI                    | Own the look, lighter bundle, Tailwind composition.           |
| Migrations        | Flyway                        | Liquibase              | Plain SQL is auditable; works with Quartz DDL out of the box. |


## 10. Known limitations & future improvements

Honest disclosures of what's *not* in the box:

- **No auth.** Anyone with network access to the API can create/delete schedules.
- **No retry policy.** A failed run is logged in `schedule_run` with `outcome=FAILED`, but is not retried automatically. Quartz misfires are handled (`MISFIRE_INSTRUCTION_NEXT_WITH_REMAINING_COUNT` for intervals, `DO_NOTHING` for cron) but app-level failures are not.
- **No rate limit / concurrency cap per schedule.** If a task takes longer than its interval, runs can overlap. Quartz `@DisallowConcurrentExecution` on the job would fix this — left out so the API stays consistent.
- **No FE pagination of run history beyond simple prev/next.**
- **Reconciler is one-direction.** It re-creates missing Quartz triggers but does not remove orphan Quartz triggers whose schedule was deleted out-of-band. In practice schedules are deleted only through the API, which already unschedules.

Planned next:

- Authentication (JWT) + per-user schedules.
- Quartz cluster mode (`isClustered=true`).
- Retry policy + DLQ for failed task executions.
- Webhook / HTTP task.
- Observability: Micrometer + Prometheus + OpenTelemetry tracing.
- Detailed run page with parameter snapshot and structured logs.
- Cron field with "next 5 fire times" preview server-side.
- E2E tests with Playwright.

## 11. AI tool usage disclosure

This project was scaffolded and developed with AI pair-programming (Cursor + Claude).
All architectural decisions, abstractions, and tradeoffs were explicitly reviewed and approved
before implementation. The AI was used as an accelerator, not as a substitute for design judgment.

## 12. Project layout

```
/backend      Spring Boot service (Java 21, Maven)
/frontend     React + TS app (Vite)
/docker       Dockerfiles, docker-compose.yml, nginx.conf
DESIGN.md     Architecture & tradeoffs (design-first document)
README.md     This file
```

