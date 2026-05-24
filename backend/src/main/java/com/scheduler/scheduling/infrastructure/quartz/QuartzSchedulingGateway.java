package com.scheduler.scheduling.infrastructure.quartz;

import com.scheduler.common.error.NotFoundException;
import com.scheduler.scheduling.domain.model.Schedule;
import com.scheduler.scheduling.domain.service.SchedulingGateway;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.*;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class QuartzSchedulingGateway implements SchedulingGateway {

    private final Scheduler scheduler;
    private final ScheduleTriggerFactory triggerFactory;

    @Override
    public void schedule(Schedule schedule) {
        try {
            JobDetail jobDetail = buildJobDetail(schedule);
            Trigger trigger = triggerFactory.build(schedule);
            if (scheduler.checkExists(jobDetail.getKey())) {
                scheduler.deleteJob(jobDetail.getKey());
            }
            scheduler.scheduleJob(jobDetail, trigger);
            log.info("Scheduled job for schedule {}", schedule.getId());
        } catch (SchedulerException e) {
            throw new IllegalStateException("Failed to schedule job: " + e.getMessage(), e);
        }
    }

    @Override
    public void reschedule(Schedule schedule) {
        try {
            JobKey jobKey = QuartzKeys.jobKey(schedule.getId());
            TriggerKey triggerKey = QuartzKeys.triggerKey(schedule.getId());
            Trigger newTrigger = triggerFactory.build(schedule);
            if (scheduler.checkExists(triggerKey)) {
                scheduler.rescheduleJob(triggerKey, newTrigger);
            } else if (scheduler.checkExists(jobKey)) {
                scheduler.scheduleJob(newTrigger);
            } else {
                schedule(schedule);
            }
            log.info("Rescheduled job for schedule {}", schedule.getId());
        } catch (SchedulerException e) {
            throw new IllegalStateException("Failed to reschedule job: " + e.getMessage(), e);
        }
    }

    @Override
    public void unschedule(UUID scheduleId) {
        try {
            scheduler.deleteJob(QuartzKeys.jobKey(scheduleId));
            log.info("Unscheduled job for schedule {}", scheduleId);
        } catch (SchedulerException e) {
            throw new IllegalStateException("Failed to unschedule job: " + e.getMessage(), e);
        }
    }

    @Override
    public void pause(UUID scheduleId) {
        try {
            scheduler.pauseJob(QuartzKeys.jobKey(scheduleId));
        } catch (SchedulerException e) {
            throw new IllegalStateException("Failed to pause job: " + e.getMessage(), e);
        }
    }

    @Override
    public void resume(UUID scheduleId) {
        try {
            scheduler.resumeJob(QuartzKeys.jobKey(scheduleId));
        } catch (SchedulerException e) {
            throw new IllegalStateException("Failed to resume job: " + e.getMessage(), e);
        }
    }

    @Override
    public void triggerNow(UUID scheduleId) {
        try {
            JobKey jobKey = QuartzKeys.jobKey(scheduleId);
            if (!scheduler.checkExists(jobKey)) {
                throw new NotFoundException(
                        "Schedule has no active Quartz job (it may have completed already)");
            }
            scheduler.triggerJob(jobKey);
        } catch (SchedulerException e) {
            throw new IllegalStateException("Failed to trigger job: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Instant> nextFireTime(UUID scheduleId) {
        try {
            Trigger trigger = scheduler.getTrigger(QuartzKeys.triggerKey(scheduleId));
            if (trigger == null) {
                return Optional.empty();
            }
            return Optional.ofNullable(trigger.getNextFireTime()).map(java.util.Date::toInstant);
        } catch (SchedulerException e) {
            return Optional.empty();
        }
    }

    private JobDetail buildJobDetail(Schedule schedule) {
        JobDataMap data = new JobDataMap();
        data.put(QuartzKeys.DATA_SCHEDULE_ID, schedule.getId().toString());
        return JobBuilder.newJob(GenericTaskJob.class)
                .withIdentity(QuartzKeys.jobKey(schedule.getId()))
                .withDescription(schedule.getName())
                .usingJobData(data)
                .storeDurably(false)
                .requestRecovery(true)
                .build();
    }
}
