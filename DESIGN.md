# Scheduler System — Architecture & Design

> Design-first document. Reviewed before implementation begins.
> Stack: React + TS (Vite) · Spring Boot 3 (Java 21) · PostgreSQL · Quartz · Docker Compose.

---

## 1. High-Level Architecture

```
+--------------------+        HTTP/JSON        +-----------------------------+
|  React + TS (Vite) | <---------------------> |  Spring Boot REST API       |
|  shadcn/ui + RQ    |                         |  (Controller -> Service)    |
+--------------------+                         |             |               |
                                               |             v               |
                                               |   ScheduleService           |
                                               |             |               |
                                               |   QuartzSchedulingGateway   |
                                               |             |               |
                                               |             v               |
                                               |   Quartz Scheduler (JDBC)   |
                                               |             |               |
                                               +-------------|---------------+
                                                             v
                                                +---------------------------+
                                                |     PostgreSQL            |
                                                |  app tables + quartz_*    |
                                                +---------------------------+
```

Key principles:
- **Layered backend** (Controller → Application Service → Domain → Infrastructure).
- **Hexagonal touches**: Quartz is hidden behind a gateway port so it can be swapped/tested.
- **Task plugin pattern**: tasks implement a single interface and register themselves via Spring; the registry exposes their metadata to the API.
- **Frontend feature-based**: each feature owns its api/hooks/components/pages.

---

## 2. Backend Architecture

### 2.1 Package layout

```
backend/
  src/main/java/com/scheduler/
    SchedulerApplication.java
    config/
      QuartzConfig.java
      WebConfig.java
      OpenApiConfig.java
    common/
      error/           # GlobalExceptionHandler, ApiError, exceptions
      validation/      # custom validators (CronValidator, ScheduleConfigValidator)
      time/            # Clock provider
    scheduling/
      api/             # @RestController + DTOs (request/response) + mappers
        ScheduleController.java
        TaskController.java
        dto/
        mapper/
      domain/
        model/         # Schedule (aggregate), ScheduleType, ScheduleStatus, etc.
        repository/    # ScheduleRepository (Spring Data interface)
        service/       # ScheduleService (interface) + impl
      infrastructure/
        persistence/
          ScheduleEntity.java          # JPA entity (separated from domain if needed)
          ScheduleJpaRepository.java
        quartz/
          QuartzSchedulingGateway.java
          GenericTaskJob.java
          QuartzKeyFactory.java
          ScheduleTriggerFactory.java
        startup/
          ScheduleBootstrapper.java    # re-sync schedules on startup
    tasks/
      api/             # TaskController already above; this exposes registry metadata
      domain/
        Task.java                 # interface
        TaskDefinition.java       # metadata
        TaskParameterDefinition.java
        TaskParameterType.java
        TaskContext.java
        TaskRegistry.java         # interface
      infrastructure/
        SpringTaskRegistry.java   # discovers @Component Tasks
      impl/
        LogTask.java
        DummyEmailTask.java
        DatabaseQueryTask.java
  src/main/resources/
    application.yml
    application-docker.yml
    db/migration/
      V1__init_schema.sql
      V2__quartz_tables.sql   # official Quartz DDL for postgres
  src/test/java/...
```

### 2.2 Domain model (Schedule aggregate)

```java
class Schedule {
  UUID id;
  String name;
  String description;
  String taskTypeId;                 // e.g. "LOG_TASK"
  ScheduleType type;                 // ONE_TIME | INTERVAL | WEEKLY | CRON
  OneTimeConfig oneTime;             // value object, nullable per type
  IntervalConfig interval;
  WeeklyConfig weekly;
  CronConfig cron;
  ZoneId timezone;                   // default UTC
  Instant startAt;                   // optional window
  Instant endAt;
  boolean enabled;
  ScheduleStatus status;             // ACTIVE | PAUSED | COMPLETED | ERROR
  Map<String, String> parameters;    // task params (stringly typed at boundary, validated by definition)
  Instant createdAt;
  Instant updatedAt;
}
```

`ScheduleType` value objects:
- `OneTimeConfig(Instant runAt)`
- `IntervalConfig(Duration every)` — minimum 1s, validated
- `WeeklyConfig(Set<DayOfWeek> days, LocalTime atTime)`
- `CronConfig(String expression)`

Persistence: single `schedule` row with all config columns nullable and a `jsonb` `parameters` column. **Why jsonb instead of a side table:** parameter shape is dictated by `TaskDefinition`, not by SQL; we never query individual parameters; jsonb keeps reads/writes atomic and the schema simple. Tradeoff: lose typed FK constraints — mitigated by validation in the service layer.

### 2.3 Task abstraction

```java
public interface Task {
  TaskDefinition definition();                  // id + display + params
  void execute(TaskContext ctx) throws TaskExecutionException;
}

public record TaskDefinition(
    String id,
    String displayName,
    String description,
    List<TaskParameterDefinition> parameters) {}

public record TaskParameterDefinition(
    String name,
    String displayName,
    TaskParameterType type,           // STRING, INTEGER, BOOLEAN, EMAIL, TEXT
    boolean required,
    String description,
    String defaultValue) {}

public interface TaskContext {
  UUID scheduleId();
  String parameter(String name);
  <T> T parameter(String name, Class<T> type);
  Instant firedAt();
  Logger logger();
}
```

Why an interface + registry:
- **Open/Closed**: new tasks = new `@Component` implementing `Task`. Zero changes elsewhere.
- **Metadata is derived from code**, single source of truth — the API at `GET /api/tasks` is generated from `TaskRegistry`.
- **Testable**: Quartz job depends on `TaskRegistry`, not concrete tasks.

`SpringTaskRegistry` autowires `List<Task>` and indexes them by `definition().id()`. Validates uniqueness at startup.

### 2.4 Quartz integration

- Persistent JobStore (`JobStoreTX`) using PostgreSQL — survives restarts.
- **One generic Quartz `Job`**: `GenericTaskJob`. It reads `scheduleId` from `JobDataMap`, loads the `Schedule`, resolves the `Task` via registry, builds a `TaskContext` from parameters, runs it, records a `ScheduleRun` audit row.
- **`QuartzSchedulingGateway`** (port):
  - `schedule(Schedule)`
  - `reschedule(Schedule)`
  - `unschedule(UUID scheduleId)`
  - `pause(UUID)` / `resume(UUID)`
  - `triggerNow(UUID)`
- **`ScheduleTriggerFactory`** translates `ScheduleType` → Quartz `Trigger`:
  - `ONE_TIME` → SimpleTrigger, repeatCount=0
  - `INTERVAL` → SimpleTrigger with repeat-forever, interval, optional end time
  - `WEEKLY` → CronTrigger built from days+time (or DailyTimeIntervalTrigger; cron is simpler and predictable)
  - `CRON` → CronTrigger
- **Startup re-sync**: `ScheduleBootstrapper` (`ApplicationReadyEvent`) doesn't re-schedule from app DB — Quartz already persists triggers. Instead it **reconciles**: for any active schedule missing a quartz trigger (e.g. wiped state), re-create it. Safer than blind re-schedule.
- Why a single generic Job: keeps Quartz wiring trivial and decouples task plugins from Quartz APIs.

### 2.5 REST API

```
GET    /api/tasks                    -> [TaskDefinitionDto]
GET    /api/schedules                -> Page<ScheduleDto>   (?page&size&sort&taskType&status)
GET    /api/schedules/{id}           -> ScheduleDto
POST   /api/schedules                -> ScheduleDto         (body: CreateScheduleRequest)
PUT    /api/schedules/{id}           -> ScheduleDto         (body: UpdateScheduleRequest)
DELETE /api/schedules/{id}           -> 204
POST   /api/schedules/{id}/pause     -> ScheduleDto
POST   /api/schedules/{id}/resume    -> ScheduleDto
POST   /api/schedules/{id}/trigger   -> 202   (manual fire once)
GET    /api/schedules/{id}/runs      -> Page<ScheduleRunDto>
```

Error envelope (RFC-7807-ish):
```json
{
  "status": 400,
  "code": "VALIDATION_FAILED",
  "message": "Cron expression is invalid",
  "timestamp": "2026-05-24T14:00:00Z",
  "errors": [{ "field": "cron.expression", "message": "Unparseable" }]
}
```

### 2.6 Validation strategy

- **DTO-level**: Jakarta Validation (`@NotBlank`, `@NotNull`, `@Size`).
- **Cross-field**: custom `@ValidScheduleConfig` validator on request — exactly one of `oneTime/interval/weekly/cron` matches `type`.
- **Cron**: validated with Quartz's `CronExpression.isValidExpression`.
- **Task parameters**: validated in `ScheduleService` against the `TaskDefinition` (required, type coercion).
- All validation errors → `ApiError` with field-level details.

### 2.7 Testing

- **Unit**: services, validators, trigger factory, task registry, individual tasks. Mockito.
- **Slice**: `@WebMvcTest` for controllers (validation + error mapping).
- **Integration**: `@SpringBootTest` with **Testcontainers Postgres** — full create/list/update/delete + Quartz scheduling flow.
- **Scheduler test**: schedule a `LogTask` every 1s, advance, assert run audit row.

---

## 3. Database Schema (v1)

```sql
CREATE TABLE schedule (
  id                  UUID PRIMARY KEY,
  name                VARCHAR(120)  NOT NULL,
  description         VARCHAR(500),
  task_type_id        VARCHAR(80)   NOT NULL,
  type                VARCHAR(20)   NOT NULL,        -- ONE_TIME | INTERVAL | WEEKLY | CRON
  one_time_at         TIMESTAMPTZ,
  interval_seconds    BIGINT,
  weekly_days         VARCHAR(40),                   -- "MON,WED,FRI"
  weekly_time         TIME,
  cron_expression     VARCHAR(120),
  timezone            VARCHAR(60)   NOT NULL DEFAULT 'UTC',
  start_at            TIMESTAMPTZ,
  end_at              TIMESTAMPTZ,
  enabled             BOOLEAN       NOT NULL DEFAULT true,
  status              VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
  parameters          JSONB         NOT NULL DEFAULT '{}'::jsonb,
  created_at          TIMESTAMPTZ   NOT NULL DEFAULT now(),
  updated_at          TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX ix_schedule_status      ON schedule(status);
CREATE INDEX ix_schedule_task_type   ON schedule(task_type_id);

CREATE TABLE schedule_run (
  id            UUID PRIMARY KEY,
  schedule_id   UUID NOT NULL REFERENCES schedule(id) ON DELETE CASCADE,
  fired_at      TIMESTAMPTZ NOT NULL,
  finished_at   TIMESTAMPTZ,
  outcome       VARCHAR(20) NOT NULL,   -- SUCCESS | FAILED
  message       TEXT
);
CREATE INDEX ix_run_schedule_fired ON schedule_run(schedule_id, fired_at DESC);
```

V2 adds the official Quartz Postgres DDL (`qrtz_*` tables) shipped with the Quartz distribution.

---

## 4. Frontend Architecture

### 4.1 Stack
- Vite + React 18 + TypeScript (strict)
- TanStack Query (server state) — no Redux/Zustand needed
- React Hook Form + Zod (forms & validation; one schema, shared between fields and submit)
- Axios (single instance with interceptors)
- shadcn/ui on TailwindCSS
- React Router v6

### 4.2 Folder layout (feature-based)

```
frontend/src/
  app/
    App.tsx
    router.tsx
    providers.tsx           # QueryClient, Theme, Toast
  components/
    ui/                     # shadcn primitives
    common/                 # PageHeader, DataTable, EmptyState, ErrorState, ConfirmDialog, LoadingSpinner
  features/
    schedules/
      api/scheduleApi.ts
      hooks/
        useSchedules.ts
        useSchedule.ts
        useCreateSchedule.ts
        useUpdateSchedule.ts
        useDeleteSchedule.ts
      components/
        ScheduleTable.tsx
        ScheduleForm.tsx
        ScheduleTypeSelector.tsx       # tabs: One-time / Interval / Weekly / Cron
        OneTimeFields.tsx
        IntervalFields.tsx
        WeeklyFields.tsx
        CronField.tsx                  # input + live validation + next-runs preview
        TaskSelector.tsx
        TaskParameterFields.tsx        # renders from TaskDefinition
        DeleteScheduleDialog.tsx
      pages/
        SchedulesListPage.tsx
        ScheduleCreatePage.tsx
        ScheduleEditPage.tsx
      schemas/scheduleSchema.ts        # Zod
      types.ts
    tasks/
      api/taskApi.ts
      hooks/useTasks.ts
      types.ts
  layouts/AppLayout.tsx
  lib/
    axios.ts
    queryClient.ts
    cron.ts                            # cronstrue + cron-parser wrappers
    datetime.ts
  styles/index.css
```

### 4.3 Dynamic task parameter rendering

`TaskParameterFields` receives `TaskDefinition.parameters` and renders the right control per `TaskParameterType` (text, number, checkbox, textarea, email). Validation is composed dynamically into a Zod schema at runtime so we get a single source of truth for required/format/typing. Submitting POSTs `{ parameters: { name: value } }`.

### 4.4 UX details

- Optimistic update on **delete** (rollback on error toast).
- Confirmation `Dialog` before delete.
- Loading: skeleton rows in table, spinner in form submit button.
- Empty state with CTA.
- Toast notifications on success/error.
- Form validation: blur + submit; cron field shows human description ("Every day at 09:00") via `cronstrue`.

---

## 5. Docker

```
docker/
  backend.Dockerfile        # multi-stage: maven build -> jre slim runtime
  frontend.Dockerfile       # multi-stage: node build -> nginx
  nginx.conf                # SPA fallback + /api proxy to backend
  docker-compose.yml
  .env.example
```

`docker-compose.yml` services:
- `postgres:16-alpine` (named volume, healthcheck)
- `backend` (depends_on postgres healthy)
- `frontend` (nginx serving built SPA, proxies `/api` to backend)

`docker compose up` starts everything; Flyway migrates on boot.

---

## 6. Key Tradeoffs (decisions made)

| Decision | Chosen | Alternative | Why |
|---|---|---|---|
| Param storage | `jsonb` column | side table | Shape is per-task; no per-key queries; simpler. |
| Task plugin | Spring `@Component` + interface | annotation scanning | Idiomatic Spring; less magic; injectable. |
| Quartz job | One generic job | one job class per task | Decouples plugins from Quartz; far less wiring. |
| Restart behavior | Reconcile against Quartz JobStore | re-schedule from app DB | Avoids duplicate triggers; Quartz already persists state. |
| State mgmt FE | TanStack Query only | Redux/Zustand | Server-state-heavy; no need for global client state. |
| Forms | RHF + Zod | Formik | Smaller, faster, better TS inference. |
| UI lib | shadcn/ui | MUI | Lighter, owns the components, matches Tailwind. |
| Migrations | Flyway | Liquibase | Plain SQL is auditable; team familiarity. |

---

## 7. Future Improvements (called out, not built)

- Auth (JWT) + per-user schedules.
- Distributed Quartz cluster mode (already supported by JobStoreTX; just enable + add instanceId).
- Run history page in FE with filters.
- Retry policy + dead-letter for failed tasks.
- Webhook task / HTTP task.
- Observability: Micrometer + Prometheus + OpenTelemetry.

---

## 8. AI Tool Usage Disclosure (will appear in README)

This project was scaffolded and developed with AI pair-programming (Cursor + Claude). All architectural decisions, abstractions, and tradeoffs were reviewed and approved by the author before implementation.
