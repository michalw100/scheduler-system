package com.scheduler.scheduling.api.dto;

import com.scheduler.scheduling.domain.model.RunOutcome;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record ScheduleRunDto(
        UUID id,
        UUID scheduleId,
        Instant firedAt,
        Instant finishedAt,
        RunOutcome outcome,
        String message
) {}
