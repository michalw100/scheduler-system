package com.scheduler.tasks.domain;

import lombok.Builder;

@Builder
public record TaskParameterDefinition(
        String name,
        String displayName,
        TaskParameterType type,
        boolean required,
        String description,
        String defaultValue
) {}
