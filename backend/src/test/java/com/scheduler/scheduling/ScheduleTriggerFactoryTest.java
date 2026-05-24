package com.scheduler.scheduling;

import com.scheduler.scheduling.domain.model.Schedule;
import com.scheduler.scheduling.domain.model.ScheduleType;
import com.scheduler.scheduling.infrastructure.quartz.ScheduleTriggerFactory;
import org.junit.jupiter.api.Test;
import org.quartz.CronTrigger;
import org.quartz.SimpleTrigger;
import org.quartz.Trigger;

import java.time.Instant;
import java.time.LocalTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ScheduleTriggerFactoryTest {

    private final ScheduleTriggerFactory factory = new ScheduleTriggerFactory();

    @Test
    void interval_trigger_is_simple_and_repeats_forever() {
        Schedule s = base();
        s.setType(ScheduleType.INTERVAL);
        s.setIntervalSeconds(30L);

        Trigger t = factory.build(s);

        assertThat(t).isInstanceOf(SimpleTrigger.class);
        SimpleTrigger st = (SimpleTrigger) t;
        assertThat(st.getRepeatInterval()).isEqualTo(30_000L);
        assertThat(st.getRepeatCount()).isEqualTo(SimpleTrigger.REPEAT_INDEFINITELY);
    }

    @Test
    void one_time_trigger_fires_once() {
        Schedule s = base();
        s.setType(ScheduleType.ONE_TIME);
        s.setOneTimeAt(Instant.now().plusSeconds(120));

        Trigger t = factory.build(s);

        assertThat(t).isInstanceOf(SimpleTrigger.class);
        assertThat(((SimpleTrigger) t).getRepeatCount()).isZero();
    }

    @Test
    void cron_trigger_uses_expression() {
        Schedule s = base();
        s.setType(ScheduleType.CRON);
        s.setCronExpression("0 0 12 * * ?");

        Trigger t = factory.build(s);

        assertThat(t).isInstanceOf(CronTrigger.class);
        assertThat(((CronTrigger) t).getCronExpression()).isEqualTo("0 0 12 * * ?");
    }

    @Test
    void weekly_trigger_builds_cron_from_days_and_time() {
        Schedule s = base();
        s.setType(ScheduleType.WEEKLY);
        s.setWeeklyDays("MON,WED");
        s.setWeeklyTime(LocalTime.of(8, 15));

        Trigger t = factory.build(s);

        assertThat(t).isInstanceOf(CronTrigger.class);
        assertThat(((CronTrigger) t).getCronExpression()).isEqualTo("0 15 8 ? * MON,WED");
    }

    private Schedule base() {
        Schedule s = new Schedule();
        s.setName("t");
        s.setTaskTypeId("LOG_TASK");
        s.setTimezone("UTC");
        s.setId(UUID.randomUUID());
        return s;
    }
}
