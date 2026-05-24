package com.scheduler.scheduling.domain.service;

import com.scheduler.common.error.ApiError;
import com.scheduler.common.error.ValidationException;
import com.scheduler.scheduling.domain.model.Schedule;
import com.scheduler.scheduling.domain.model.ScheduleType;
import com.scheduler.tasks.domain.TaskDefinition;
import com.scheduler.tasks.domain.TaskParameterDefinition;
import com.scheduler.tasks.domain.TaskParameterType;
import com.scheduler.tasks.domain.TaskRegistry;
import lombok.RequiredArgsConstructor;
import org.quartz.CronExpression;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ScheduleConfigValidator {

    private final TaskRegistry taskRegistry;

    public void validate(Schedule schedule) {
        List<ApiError.FieldViolation> errors = new ArrayList<>();

        validateTimezone(schedule, errors);
        validateTypeConfig(schedule, errors);
        validateWindow(schedule, errors);
        validateTaskAndParameters(schedule, errors);

        if (!errors.isEmpty()) {
            throw new ValidationException("Schedule validation failed", errors);
        }
    }

    private void validateTimezone(Schedule s, List<ApiError.FieldViolation> errors) {
        try {
            ZoneId.of(s.getTimezone());
        } catch (Exception e) {
            errors.add(new ApiError.FieldViolation("timezone", "Unknown timezone: " + s.getTimezone()));
        }
    }

    private void validateTypeConfig(Schedule s, List<ApiError.FieldViolation> errors) {
        ScheduleType type = s.getType();
        if (type == null) {
            errors.add(new ApiError.FieldViolation("type", "Schedule type is required"));
            return;
        }
        switch (type) {
            case ONE_TIME -> {
                if (s.getOneTimeAt() == null) {
                    errors.add(new ApiError.FieldViolation("oneTimeAt", "Required for ONE_TIME schedule"));
                } else if (s.getOneTimeAt().isBefore(Instant.now().minusSeconds(5))) {
                    errors.add(new ApiError.FieldViolation("oneTimeAt", "Must be in the future"));
                }
            }
            case INTERVAL -> {
                if (s.getIntervalSeconds() == null || s.getIntervalSeconds() < 1) {
                    errors.add(new ApiError.FieldViolation("intervalSeconds", "Must be >= 1"));
                }
            }
            case WEEKLY -> {
                Set<DayOfWeek> days = parseDays(s.getWeeklyDays());
                if (days.isEmpty()) {
                    errors.add(new ApiError.FieldViolation("weeklyDays", "At least one day is required"));
                }
                if (s.getWeeklyTime() == null) {
                    errors.add(new ApiError.FieldViolation("weeklyTime", "Required for WEEKLY schedule"));
                }
            }
            case CRON -> {
                if (s.getCronExpression() == null || s.getCronExpression().isBlank()) {
                    errors.add(new ApiError.FieldViolation("cronExpression", "Required for CRON schedule"));
                } else if (!CronExpression.isValidExpression(s.getCronExpression())) {
                    errors.add(new ApiError.FieldViolation("cronExpression", "Invalid cron expression"));
                }
            }
        }
    }

    private void validateWindow(Schedule s, List<ApiError.FieldViolation> errors) {
        if (s.getStartAt() != null && s.getEndAt() != null
                && s.getEndAt().isBefore(s.getStartAt())) {
            errors.add(new ApiError.FieldViolation("endAt", "Must be after startAt"));
        }
    }

    private void validateTaskAndParameters(Schedule s, List<ApiError.FieldViolation> errors) {
        if (s.getTaskTypeId() == null || s.getTaskTypeId().isBlank()) {
            errors.add(new ApiError.FieldViolation("taskTypeId", "Task type is required"));
            return;
        }
        var maybeTask = taskRegistry.find(s.getTaskTypeId());
        if (maybeTask.isEmpty()) {
            errors.add(new ApiError.FieldViolation("taskTypeId",
                    "Unknown task type: " + s.getTaskTypeId()));
            return;
        }
        TaskDefinition def = maybeTask.get().definition();
        for (TaskParameterDefinition p : def.parameters()) {
            String value = s.getParameters().get(p.name());
            if (p.required() && (value == null || value.isBlank())) {
                errors.add(new ApiError.FieldViolation(
                        "parameters." + p.name(),
                        "Required parameter is missing"));
                continue;
            }
            if (value != null && !value.isBlank()) {
                validateParameterValue(p, value, errors);
            }
        }
        var knownParams = def.parameters().stream().map(TaskParameterDefinition::name).collect(Collectors.toSet());
        for (String key : s.getParameters().keySet()) {
            if (!knownParams.contains(key)) {
                errors.add(new ApiError.FieldViolation(
                        "parameters." + key,
                        "Unknown parameter for task " + def.id()));
            }
        }
    }

    private void validateParameterValue(TaskParameterDefinition p, String value,
                                        List<ApiError.FieldViolation> errors) {
        TaskParameterType type = p.type();
        try {
            switch (type) {
                case INTEGER -> Long.parseLong(value);
                case BOOLEAN -> {
                    if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
                        throw new IllegalArgumentException();
                    }
                }
                case EMAIL -> {
                    if (!value.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
                        throw new IllegalArgumentException();
                    }
                }
                case STRING, TEXT -> { /* free-form */ }
            }
        } catch (Exception e) {
            errors.add(new ApiError.FieldViolation(
                    "parameters." + p.name(),
                    "Invalid value for type " + type));
        }
    }

    private static final Map<String, DayOfWeek> DAY_ALIASES = Map.ofEntries(
            Map.entry("MON", DayOfWeek.MONDAY),
            Map.entry("TUE", DayOfWeek.TUESDAY),
            Map.entry("WED", DayOfWeek.WEDNESDAY),
            Map.entry("THU", DayOfWeek.THURSDAY),
            Map.entry("FRI", DayOfWeek.FRIDAY),
            Map.entry("SAT", DayOfWeek.SATURDAY),
            Map.entry("SUN", DayOfWeek.SUNDAY)
    );

    public static Set<DayOfWeek> parseDays(String raw) {
        if (raw == null || raw.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(String::toUpperCase)
                .map(ScheduleConfigValidator::resolveDay)
                .collect(Collectors.toCollection(java.util.LinkedHashSet::new));
    }

    private static DayOfWeek resolveDay(String token) {
        DayOfWeek alias = DAY_ALIASES.get(token);
        if (alias != null) return alias;
        try {
            return DayOfWeek.valueOf(token);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown day: " + token);
        }
    }
}
