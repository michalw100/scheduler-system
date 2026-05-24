package com.scheduler.scheduling;

import com.scheduler.common.error.ValidationException;
import com.scheduler.scheduling.domain.model.Schedule;
import com.scheduler.scheduling.domain.model.ScheduleType;
import com.scheduler.scheduling.domain.service.ScheduleConfigValidator;
import com.scheduler.tasks.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ScheduleConfigValidatorTest {

    private ScheduleConfigValidator validator;

    private static final TaskDefinition LOG_DEF = TaskDefinition.builder()
            .id("LOG_TASK")
            .displayName("Log Task")
            .parameters(List.of(
                    TaskParameterDefinition.builder()
                            .name("message").type(TaskParameterType.STRING).required(true).build()))
            .build();

    @BeforeEach
    void setup() {
        TaskRegistry registry = new TaskRegistry() {
            @Override public List<TaskDefinition> definitions() { return List.of(LOG_DEF); }
            @Override public Optional<Task> find(String id) {
                if ("LOG_TASK".equals(id)) {
                    return Optional.of(new Task() {
                        @Override public TaskDefinition definition() { return LOG_DEF; }
                        @Override public void execute(TaskContext context) {}
                    });
                }
                return Optional.empty();
            }
        };
        validator = new ScheduleConfigValidator(registry);
    }

    @Test
    void accepts_valid_cron_schedule() {
        Schedule s = base();
        s.setType(ScheduleType.CRON);
        s.setCronExpression("0 0/5 * * * ?");
        validator.validate(s);
    }

    @Test
    void rejects_invalid_cron() {
        Schedule s = base();
        s.setType(ScheduleType.CRON);
        s.setCronExpression("not-a-cron");
        assertThatThrownBy(() -> validator.validate(s))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void rejects_missing_required_param() {
        Schedule s = base();
        s.setType(ScheduleType.INTERVAL);
        s.setIntervalSeconds(60L);
        s.setParameters(new HashMap<>());
        assertThatThrownBy(() -> validator.validate(s))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("validation");
    }

    @Test
    void rejects_unknown_task() {
        Schedule s = base();
        s.setTaskTypeId("NOPE");
        s.setType(ScheduleType.INTERVAL);
        s.setIntervalSeconds(10L);
        assertThatThrownBy(() -> validator.validate(s))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void rejects_weekly_with_no_days() {
        Schedule s = base();
        s.setType(ScheduleType.WEEKLY);
        s.setWeeklyDays("");
        s.setWeeklyTime(LocalTime.of(9, 0));
        assertThatThrownBy(() -> validator.validate(s))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void accepts_weekly_with_days_and_time() {
        Schedule s = base();
        s.setType(ScheduleType.WEEKLY);
        s.setWeeklyDays("MON,WED,FRI");
        s.setWeeklyTime(LocalTime.of(9, 30));
        validator.validate(s);
    }

    @Test
    void rejects_past_one_time() {
        Schedule s = base();
        s.setType(ScheduleType.ONE_TIME);
        s.setOneTimeAt(Instant.now().minusSeconds(3600));
        assertThatThrownBy(() -> validator.validate(s))
                .isInstanceOf(ValidationException.class);
    }

    private Schedule base() {
        Schedule s = new Schedule();
        s.setName("test");
        s.setTaskTypeId("LOG_TASK");
        s.setTimezone("UTC");
        Map<String, String> params = new HashMap<>();
        params.put("message", "hello");
        s.setParameters(params);
        return s;
    }
}
