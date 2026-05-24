package com.scheduler.tasks.domain;

import java.util.List;
import java.util.Optional;

public interface TaskRegistry {

    List<TaskDefinition> definitions();

    Optional<Task> find(String taskId);

    default Task require(String taskId) {
        return find(taskId).orElseThrow(
                () -> new IllegalArgumentException("Unknown task: " + taskId));
    }
}
