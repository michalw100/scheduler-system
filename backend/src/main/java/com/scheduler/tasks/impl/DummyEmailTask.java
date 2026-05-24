package com.scheduler.tasks.impl;

import com.scheduler.tasks.domain.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Slf4j
public class DummyEmailTask implements Task {

    public static final String ID = "DUMMY_EMAIL_TASK";

    private static final TaskDefinition DEFINITION = TaskDefinition.builder()
            .id(ID)
            .displayName("Dummy Email Task")
            .description("Simulates sending an email (no real SMTP).")
            .parameters(List.of(
                    TaskParameterDefinition.builder()
                            .name("to")
                            .displayName("Recipient")
                            .type(TaskParameterType.EMAIL)
                            .required(true)
                            .description("Recipient email address")
                            .build(),
                    TaskParameterDefinition.builder()
                            .name("subject")
                            .displayName("Subject")
                            .type(TaskParameterType.STRING)
                            .required(true)
                            .build(),
                    TaskParameterDefinition.builder()
                            .name("body")
                            .displayName("Body")
                            .type(TaskParameterType.TEXT)
                            .required(false)
                            .build()
            ))
            .build();

    @Override
    public TaskDefinition definition() {
        return DEFINITION;
    }

    @Override
    public void execute(TaskContext ctx) {
        log.info("[email] to={} subject={} body={} (schedule={})",
                ctx.parameter("to"),
                ctx.parameter("subject"),
                ctx.parameterOrDefault("body", ""),
                ctx.scheduleName());
    }
}
