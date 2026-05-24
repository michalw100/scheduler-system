package com.scheduler.scheduling.api.dto;

import com.scheduler.scheduling.domain.model.ScheduleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalTime;
import java.util.Map;

public record SaveScheduleRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 500) String description,
        @NotBlank @Size(max = 80) String taskTypeId,
        @NotNull ScheduleType type,
        Instant oneTimeAt,
        Long intervalSeconds,
        String weeklyDays,
        LocalTime weeklyTime,
        String cronExpression,
        String timezone,
        Instant startAt,
        Instant endAt,
        Boolean enabled,
        Map<String, String> parameters
) {}
