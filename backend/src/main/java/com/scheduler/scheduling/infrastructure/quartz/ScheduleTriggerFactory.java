package com.scheduler.scheduling.infrastructure.quartz;

import com.scheduler.scheduling.domain.model.Schedule;
import com.scheduler.scheduling.domain.service.ScheduleConfigValidator;
import org.quartz.*;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class ScheduleTriggerFactory {

    public Trigger build(Schedule s) {
        TriggerBuilder<Trigger> base = TriggerBuilder.newTrigger()
                .withIdentity(QuartzKeys.triggerKey(s.getId()))
                .withDescription(s.getName())
                .usingJobData(QuartzKeys.DATA_SCHEDULE_ID, s.getId().toString());

        if (s.getStartAt() != null) {
            base.startAt(Date.from(s.getStartAt()));
        } else {
            base.startNow();
        }
        if (s.getEndAt() != null) {
            base.endAt(Date.from(s.getEndAt()));
        }

        return switch (s.getType()) {
            case ONE_TIME -> buildOneTime(s, base);
            case INTERVAL -> buildInterval(s, base);
            case WEEKLY   -> buildWeekly(s, base);
            case CRON     -> buildCron(s, base);
        };
    }

    private Trigger buildOneTime(Schedule s, TriggerBuilder<Trigger> base) {
        return base
                .startAt(Date.from(s.getOneTimeAt()))
                .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                        .withMisfireHandlingInstructionFireNow())
                .build();
    }

    private Trigger buildInterval(Schedule s, TriggerBuilder<Trigger> base) {
        return base
                .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                        .withIntervalInSeconds(s.getIntervalSeconds().intValue())
                        .repeatForever()
                        .withMisfireHandlingInstructionNextWithRemainingCount())
                .build();
    }

    private Trigger buildWeekly(Schedule s, TriggerBuilder<Trigger> base) {
        Set<DayOfWeek> days = ScheduleConfigValidator.parseDays(s.getWeeklyDays());
        LocalTime time = s.getWeeklyTime();
        String cron = weeklyToCron(days, time);
        return base
                .withSchedule(CronScheduleBuilder.cronSchedule(cron)
                        .inTimeZone(java.util.TimeZone.getTimeZone(ZoneId.of(s.getTimezone())))
                        .withMisfireHandlingInstructionDoNothing())
                .build();
    }

    private Trigger buildCron(Schedule s, TriggerBuilder<Trigger> base) {
        return base
                .withSchedule(CronScheduleBuilder.cronSchedule(s.getCronExpression())
                        .inTimeZone(java.util.TimeZone.getTimeZone(ZoneId.of(s.getTimezone())))
                        .withMisfireHandlingInstructionDoNothing())
                .build();
    }

    static String weeklyToCron(Set<DayOfWeek> days, LocalTime time) {
        String dayPart = days.stream()
                .map(ScheduleTriggerFactory::quartzDay)
                .collect(Collectors.joining(","));
        return "0 %d %d ? * %s".formatted(time.getMinute(), time.getHour(), dayPart);
    }

    private static String quartzDay(DayOfWeek d) {
        return switch (d) {
            case SUNDAY    -> "SUN";
            case MONDAY    -> "MON";
            case TUESDAY   -> "TUE";
            case WEDNESDAY -> "WED";
            case THURSDAY  -> "THU";
            case FRIDAY    -> "FRI";
            case SATURDAY  -> "SAT";
        };
    }
}
