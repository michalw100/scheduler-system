package com.scheduler.scheduling.infrastructure.quartz;

import com.scheduler.common.error.NotFoundException;
import com.scheduler.scheduling.domain.model.RunOutcome;
import com.scheduler.scheduling.domain.model.Schedule;
import com.scheduler.scheduling.domain.model.ScheduleRun;
import com.scheduler.scheduling.domain.model.ScheduleType;
import com.scheduler.scheduling.domain.repository.ScheduleRepository;
import com.scheduler.scheduling.domain.repository.ScheduleRunRepository;
import com.scheduler.tasks.domain.Task;
import com.scheduler.tasks.domain.TaskContext;
import com.scheduler.tasks.domain.TaskRegistry;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
@Slf4j
public class GenericTaskJob implements Job {

    @Autowired private ScheduleRepository scheduleRepository;
    @Autowired private ScheduleRunRepository runRepository;
    @Autowired private TaskRegistry taskRegistry;

    @Override
    public void execute(JobExecutionContext context) {
        String idStr = context.getMergedJobDataMap().getString(QuartzKeys.DATA_SCHEDULE_ID);
        UUID scheduleId = UUID.fromString(idStr);
        Instant firedAt = context.getFireTime() != null
                ? context.getFireTime().toInstant()
                : Instant.now();

        Schedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new NotFoundException("Schedule not found: " + scheduleId));

        Task task = taskRegistry.require(schedule.getTaskTypeId());

        ScheduleRun.ScheduleRunBuilder runBuilder = ScheduleRun.builder()
                .scheduleId(scheduleId)
                .firedAt(firedAt);

        try {
            task.execute(toContext(schedule, firedAt));
            runRepository.save(runBuilder
                    .outcome(RunOutcome.SUCCESS)
                    .finishedAt(Instant.now())
                    .message("OK")
                    .build());
        } catch (Exception e) {
            log.error("Task {} failed for schedule {}: {}", schedule.getTaskTypeId(), scheduleId, e.getMessage(), e);
            runRepository.save(runBuilder
                    .outcome(RunOutcome.FAILED)
                    .finishedAt(Instant.now())
                    .message(truncate(e.getMessage(), 2000))
                    .build());
        }

        if (schedule.getType() == ScheduleType.ONE_TIME) {
            schedule.markCompleted();
            scheduleRepository.save(schedule);
        }
    }

    private TaskContext toContext(Schedule s, Instant firedAt) {
        Map<String, String> params = Map.copyOf(s.getParameters());
        return new TaskContext() {
            @Override public UUID scheduleId()   { return s.getId(); }
            @Override public String scheduleName() { return s.getName(); }
            @Override public Instant firedAt()   { return firedAt; }
            @Override public Map<String, String> parameters() { return params; }
        };
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
