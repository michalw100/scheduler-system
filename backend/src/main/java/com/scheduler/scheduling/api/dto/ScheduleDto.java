package com.scheduler.scheduling.api.dto;

import com.scheduler.scheduling.domain.model.ScheduleStatus;
import com.scheduler.scheduling.domain.model.ScheduleType;
import lombok.Builder;

import java.time.Instant;
import java.time.LocalTime;
import java.util.Map;
import java.util.UUID;

@Builder
public record ScheduleDto(
        UUID id,
        String name,
        String description,
        String taskTypeId,
        ScheduleType type,
        Instant oneTimeAt,
        Long intervalSeconds,
        String weeklyDays,
        LocalTime weeklyTime,
        String cronExpression,
        String timezone,
        Instant startAt,
        Instant endAt,
        boolean enabled,
        ScheduleStatus status,
        Map<String, String> parameters,
        Instant nextFireTime,
        Instant createdAt,
        Instant updatedAt
) {}
