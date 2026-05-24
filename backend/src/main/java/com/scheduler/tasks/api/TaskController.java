package com.scheduler.tasks.api;

import com.scheduler.tasks.api.dto.TaskDefinitionDto;
import com.scheduler.tasks.api.dto.TaskParameterDto;
import com.scheduler.tasks.domain.TaskDefinition;
import com.scheduler.tasks.domain.TaskRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskRegistry registry;

    @GetMapping
    public List<TaskDefinitionDto> list() {
        return registry.definitions().stream().map(this::toDto).toList();
    }

    private TaskDefinitionDto toDto(TaskDefinition d) {
        List<TaskParameterDto> params = d.parameters().stream()
                .map(p -> new TaskParameterDto(
                        p.name(), p.displayName(), p.type(), p.required(),
                        p.description(), p.defaultValue()))
                .toList();
        return new TaskDefinitionDto(d.id(), d.displayName(), d.description(), params);
    }
}
