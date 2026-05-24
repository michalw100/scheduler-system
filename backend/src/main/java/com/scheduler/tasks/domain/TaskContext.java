package com.scheduler.tasks.domain;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public interface TaskContext {

    UUID scheduleId();

    String scheduleName();

    Instant firedAt();

    Map<String, String> parameters();

    default String parameter(String name) {
        return parameters().get(name);
    }

    default String parameterOrDefault(String name, String defaultValue) {
        return parameters().getOrDefault(name, defaultValue);
    }
}
