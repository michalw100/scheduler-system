package com.scheduler.tasks.domain;

import lombok.Builder;

import java.util.List;

@Builder
public record TaskDefinition(
        String id,
        String displayName,
        String description,
        List<TaskParameterDefinition> parameters
) {
    public TaskParameterDefinition parameter(String name) {
        return parameters.stream()
                .filter(p -> p.name().equals(name))
                .findFirst()
                .orElse(null);
    }
}
