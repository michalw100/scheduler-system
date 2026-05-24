CREATE TABLE schedule (
    id                  UUID PRIMARY KEY,
    name                VARCHAR(120)    NOT NULL,
    description         VARCHAR(500),
    task_type_id        VARCHAR(80)     NOT NULL,
    type                VARCHAR(20)     NOT NULL,
    one_time_at         TIMESTAMPTZ,
    interval_seconds    BIGINT,
    weekly_days         VARCHAR(60),
    weekly_time         TIME,
    cron_expression     VARCHAR(120),
    timezone            VARCHAR(60)     NOT NULL DEFAULT 'UTC',
    start_at            TIMESTAMPTZ,
    end_at              TIMESTAMPTZ,
    enabled             BOOLEAN         NOT NULL DEFAULT TRUE,
    status              VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE',
    parameters          JSONB           NOT NULL DEFAULT '{}'::jsonb,
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ     NOT NULL DEFAULT now()
);

CREATE INDEX ix_schedule_status      ON schedule(status);
CREATE INDEX ix_schedule_task_type   ON schedule(task_type_id);
CREATE INDEX ix_schedule_created_at  ON schedule(created_at DESC);

CREATE TABLE schedule_run (
    id            UUID PRIMARY KEY,
    schedule_id   UUID NOT NULL REFERENCES schedule(id) ON DELETE CASCADE,
    fired_at      TIMESTAMPTZ NOT NULL,
    finished_at   TIMESTAMPTZ,
    outcome       VARCHAR(20) NOT NULL,
    message       TEXT
);

CREATE INDEX ix_run_schedule_fired ON schedule_run(schedule_id, fired_at DESC);
