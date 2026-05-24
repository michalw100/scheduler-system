package com.scheduler.scheduling.domain.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "schedule")
@Getter
@Setter
@NoArgsConstructor
public class Schedule {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "task_type_id", nullable = false, length = 80)
    private String taskTypeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ScheduleType type;

    @Column(name = "one_time_at")
    private Instant oneTimeAt;

    @Column(name = "interval_seconds")
    private Long intervalSeconds;

    @Column(name = "weekly_days", length = 60)
    private String weeklyDays;

    @Column(name = "weekly_time")
    private LocalTime weeklyTime;

    @Column(name = "cron_expression", length = 120)
    private String cronExpression;

    @Column(nullable = false, length = 60)
    private String timezone;

    @Column(name = "start_at")
    private Instant startAt;

    @Column(name = "end_at")
    private Instant endAt;

    @Column(nullable = false)
    private boolean enabled;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ScheduleStatus status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "parameters", nullable = false, columnDefinition = "jsonb")
    private Map<String, String> parameters = new HashMap<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (timezone == null) {
            timezone = "UTC";
        }
        if (status == null) {
            status = ScheduleStatus.ACTIVE;
        }
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void pause() {
        if (status == ScheduleStatus.ACTIVE) {
            this.status = ScheduleStatus.PAUSED;
        }
    }

    public void resume() {
        if (status == ScheduleStatus.PAUSED) {
            this.status = ScheduleStatus.ACTIVE;
        }
    }

    public void markCompleted() {
        this.status = ScheduleStatus.COMPLETED;
    }

    public void markError() {
        this.status = ScheduleStatus.ERROR;
    }
}
