package com.scheduler.tasks.impl;

import com.scheduler.tasks.domain.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class DatabaseQueryTask implements Task {

    public static final String ID = "DB_QUERY_TASK";

    private static final TaskDefinition DEFINITION = TaskDefinition.builder()
            .id(ID)
            .displayName("Database Query Task")
            .description("Executes a read-only SQL query (SELECT only) and logs the row count.")
            .parameters(List.of(
                    TaskParameterDefinition.builder()
                            .name("sql")
                            .displayName("SQL")
                            .type(TaskParameterType.TEXT)
                            .required(true)
                            .description("SELECT statement to execute")
                            .build(),
                    TaskParameterDefinition.builder()
                            .name("maxRows")
                            .displayName("Max rows to log")
                            .type(TaskParameterType.INTEGER)
                            .required(false)
                            .defaultValue("10")
                            .build()
            ))
            .build();

    private final JdbcTemplate jdbcTemplate;

    @Override
    public TaskDefinition definition() {
        return DEFINITION;
    }

    @Override
    public void execute(TaskContext ctx) {
        String sql = ctx.parameter("sql");
        if (sql == null || sql.isBlank()) {
            throw new TaskExecutionException("SQL parameter is required");
        }
        String trimmed = sql.trim().toLowerCase(Locale.ROOT);
        if (!trimmed.startsWith("select")) {
            throw new TaskExecutionException("Only SELECT statements are allowed");
        }
        int maxRows = Integer.parseInt(ctx.parameterOrDefault("maxRows", "10"));
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
        log.info("[db-query] schedule={} rows={} sample={}",
                ctx.scheduleName(), rows.size(),
                rows.stream().limit(maxRows).toList());
    }
}
