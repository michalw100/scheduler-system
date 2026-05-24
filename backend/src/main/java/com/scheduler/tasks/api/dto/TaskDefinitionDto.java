package com.scheduler.tasks.api.dto;

import java.util.List;

public record TaskDefinitionDto(
        String id,
        String displayName,
        String description,
        List<TaskParameterDto> parameters
) {}
