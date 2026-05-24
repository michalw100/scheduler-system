package com.scheduler.scheduling.infrastructure.quartz;

import org.quartz.JobKey;
import org.quartz.TriggerKey;

import java.util.UUID;

public final class QuartzKeys {

    public static final String JOB_GROUP = "schedules";
    public static final String TRIGGER_GROUP = "schedules";
    public static final String DATA_SCHEDULE_ID = "scheduleId";

    private QuartzKeys() {}

    public static JobKey jobKey(UUID scheduleId) {
        return new JobKey("schedule-" + scheduleId, JOB_GROUP);
    }

    public static TriggerKey triggerKey(UUID scheduleId) {
        return new TriggerKey("trigger-" + scheduleId, TRIGGER_GROUP);
    }
}
