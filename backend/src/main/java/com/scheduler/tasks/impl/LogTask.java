package com.scheduler.tasks.impl;

import com.scheduler.tasks.domain.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Slf4j
public class LogTask implements Task {

    public static final String ID = "LOG_TASK";

    private static final TaskDefinition DEFINITION = TaskDefinition.builder()
            .id(ID)
            .displayName("Log Task")
            .description("Writes a message to the application log.")
            .parameters(List.of(
                    TaskParameterDefinition.builder()
                            .name("message")
                            .displayName("Message")
                            .type(TaskParameterType.TEXT)
                            .required(true)
                            .description("Message to write to the log")
                            .build(),
                    TaskParameterDefinition.builder()
                            .name("level")
                            .displayName("Log Level")
                            .type(TaskParameterType.STRING)
                            .required(false)
                            .defaultValue("INFO")
                            .description("INFO | WARN | ERROR")
                            .build()
            ))
            .build();

    @Override
    public TaskDefinition definition() {
        return DEFINITION;
    }

    @Override
    public void execute(TaskContext ctx) {
        String level = ctx.parameterOrDefault("level", "INFO").toUpperCase();
        String message = ctx.parameter("message");
        String line = "[%s] %s -> %s".formatted(ctx.scheduleName(), ctx.firedAt(), message);
        switch (level) {
            case "WARN"  -> log.warn(line);
            case "ERROR" -> log.error(line);
            default      -> log.info(line);
        }
    }
}
