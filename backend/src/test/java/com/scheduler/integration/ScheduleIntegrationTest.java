package com.scheduler.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scheduler.scheduling.api.dto.SaveScheduleRequest;
import com.scheduler.scheduling.domain.model.ScheduleType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.time.LocalTime;
import java.util.Map;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ScheduleIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void quartzProps(DynamicPropertyRegistry r) {
        r.add("spring.quartz.properties.org.quartz.jobStore.driverDelegateClass",
              () -> "org.quartz.impl.jdbcjobstore.PostgreSQLDelegate");
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void lists_predefined_tasks() throws Exception {
        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == 'LOG_TASK')]").exists())
                .andExpect(jsonPath("$[?(@.id == 'DUMMY_EMAIL_TASK')]").exists())
                .andExpect(jsonPath("$[?(@.id == 'DB_QUERY_TASK')]").exists());
    }

    @Test
    void create_get_update_delete_schedule() throws Exception {
        SaveScheduleRequest create = new SaveScheduleRequest(
                "log every minute",
                "test",
                "LOG_TASK",
                ScheduleType.INTERVAL,
                null,
                60L,
                null, null, null,
                "UTC",
                null, null,
                true,
                Map.of("message", "hello")
        );

        String createdJson = mockMvc.perform(post("/api/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(create)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(notNullValue()))
                .andReturn().getResponse().getContentAsString();

        String id = objectMapper.readTree(createdJson).get("id").asText();

        mockMvc.perform(get("/api/schedules/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("log every minute"));

        SaveScheduleRequest update = new SaveScheduleRequest(
                "renamed",
                "updated",
                "LOG_TASK",
                ScheduleType.INTERVAL,
                null,
                120L,
                null, null, null,
                "UTC",
                null, null,
                true,
                Map.of("message", "still here")
        );
        mockMvc.perform(put("/api/schedules/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("renamed"))
                .andExpect(jsonPath("$.intervalSeconds").value(120));

        mockMvc.perform(post("/api/schedules/" + id + "/pause"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAUSED"));

        mockMvc.perform(post("/api/schedules/" + id + "/resume"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mockMvc.perform(delete("/api/schedules/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/schedules/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejects_invalid_cron() throws Exception {
        SaveScheduleRequest bad = new SaveScheduleRequest(
                "bad",
                null,
                "LOG_TASK",
                ScheduleType.CRON,
                null, null, null, null,
                "not-a-cron",
                "UTC",
                null, null,
                true,
                Map.of("message", "x")
        );
        mockMvc.perform(post("/api/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void rejects_past_one_time() throws Exception {
        SaveScheduleRequest bad = new SaveScheduleRequest(
                "past",
                null,
                "LOG_TASK",
                ScheduleType.ONE_TIME,
                Instant.now().minusSeconds(3600),
                null, null, null, null,
                "UTC",
                null, null,
                true,
                Map.of("message", "x")
        );
        mockMvc.perform(post("/api/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void creates_one_time_schedule() throws Exception {
        SaveScheduleRequest req = new SaveScheduleRequest(
                "future one-time",
                null,
                "LOG_TASK",
                ScheduleType.ONE_TIME,
                Instant.now().plusSeconds(3600),
                null, null, null, null,
                "UTC",
                null, null,
                true,
                Map.of("message", "hi")
        );
        mockMvc.perform(post("/api/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("ONE_TIME"))
                .andExpect(jsonPath("$.nextFireTime").value(notNullValue()));
    }

    @Test
    void creates_weekly_schedule_with_abbreviated_days() throws Exception {
        SaveScheduleRequest req = new SaveScheduleRequest(
                "every mon/wed",
                null,
                "LOG_TASK",
                ScheduleType.WEEKLY,
                null, null,
                "MON,WED",
                LocalTime.of(9, 30),
                null,
                "UTC",
                null, null,
                true,
                Map.of("message", "weekly hi")
        );
        mockMvc.perform(post("/api/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("WEEKLY"))
                .andExpect(jsonPath("$.weeklyDays").value("MON,WED"))
                .andExpect(jsonPath("$.nextFireTime").value(notNullValue()));
    }

    @Test
    void creates_cron_schedule() throws Exception {
        SaveScheduleRequest req = new SaveScheduleRequest(
                "every 5 min",
                null,
                "LOG_TASK",
                ScheduleType.CRON,
                null, null, null, null,
                "0 0/5 * * * ?",
                "UTC",
                null, null,
                true,
                Map.of("message", "cron hi")
        );
        mockMvc.perform(post("/api/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("CRON"))
                .andExpect(jsonPath("$.cronExpression").value("0 0/5 * * * ?"))
                .andExpect(jsonPath("$.nextFireTime").value(notNullValue()));
    }

    @Test
    void lists_schedules_filterable_by_task_type() throws Exception {
        var req = new SaveScheduleRequest(
                "filter-target", null, "LOG_TASK", ScheduleType.INTERVAL,
                null, 30L, null, null, null, "UTC", null, null, true,
                Map.of("message", "x"));
        mockMvc.perform(post("/api/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/schedules").param("taskTypeId", "LOG_TASK"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[?(@.taskTypeId == 'LOG_TASK')]").exists());
    }
}
