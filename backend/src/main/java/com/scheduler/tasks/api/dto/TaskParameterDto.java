package com.scheduler.tasks.api.dto;

import com.scheduler.tasks.domain.TaskParameterType;

public record TaskParameterDto(
        String name,
        String displayName,
        TaskParameterType type,
        boolean required,
        String description,
        String defaultValue
) {}
