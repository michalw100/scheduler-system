package com.scheduler.scheduling;

import com.scheduler.scheduling.domain.model.RunOutcome;
import com.scheduler.scheduling.domain.model.Schedule;
import com.scheduler.scheduling.domain.model.ScheduleRun;
import com.scheduler.scheduling.domain.repository.ScheduleRepository;
import com.scheduler.scheduling.domain.repository.ScheduleRunRepository;
import com.scheduler.scheduling.infrastructure.quartz.GenericTaskJob;
import com.scheduler.scheduling.infrastructure.quartz.QuartzKeys;
import com.scheduler.tasks.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class GenericTaskJobTest {

    private ScheduleRepository scheduleRepository;
    private ScheduleRunRepository runRepository;
    private TaskRegistry registry;
    private GenericTaskJob job;
    private Schedule schedule;
    private UUID scheduleId;

    @BeforeEach
    void setUp() throws Exception {
        scheduleRepository = mock(ScheduleRepository.class);
        runRepository = mock(ScheduleRunRepository.class);
        registry = mock(TaskRegistry.class);

        job = new GenericTaskJob();
        inject(job, "scheduleRepository", scheduleRepository);
        inject(job, "runRepository", runRepository);
        inject(job, "taskRegistry", registry);

        scheduleId = UUID.randomUUID();
        schedule = new Schedule();
        schedule.setId(scheduleId);
        schedule.setName("test");
        schedule.setTaskTypeId("LOG_TASK");
        schedule.setParameters(new HashMap<>());
        when(scheduleRepository.findById(scheduleId)).thenReturn(Optional.of(schedule));
    }

    @Test
    void records_success_run_when_task_completes() {
        Task task = stubTask(ctx -> { /* success */ });
        when(registry.require("LOG_TASK")).thenReturn(task);

        job.execute(jobContext(scheduleId, Instant.now()));

        ArgumentCaptor<ScheduleRun> captor = ArgumentCaptor.forClass(ScheduleRun.class);
        verify(runRepository).save(captor.capture());
        ScheduleRun saved = captor.getValue();
        assertThat(saved.getScheduleId()).isEqualTo(scheduleId);
        assertThat(saved.getOutcome()).isEqualTo(RunOutcome.SUCCESS);
        assertThat(saved.getFinishedAt()).isNotNull();
    }

    @Test
    void records_failed_run_when_task_throws() {
        Task task = stubTask(ctx -> { throw new TaskExecutionException("boom"); });
        when(registry.require("LOG_TASK")).thenReturn(task);

        job.execute(jobContext(scheduleId, Instant.now()));

        ArgumentCaptor<ScheduleRun> captor = ArgumentCaptor.forClass(ScheduleRun.class);
        verify(runRepository).save(captor.capture());
        ScheduleRun saved = captor.getValue();
        assertThat(saved.getOutcome()).isEqualTo(RunOutcome.FAILED);
        assertThat(saved.getMessage()).contains("boom");
    }

    private static Task stubTask(java.util.function.Consumer<TaskContext> behavior) {
        TaskDefinition def = TaskDefinition.builder()
                .id("LOG_TASK").displayName("Log").parameters(List.of()).build();
        return new Task() {
            @Override public TaskDefinition definition() { return def; }
            @Override public void execute(TaskContext ctx) { behavior.accept(ctx); }
        };
    }

    private static JobExecutionContext jobContext(UUID scheduleId, Instant firedAt) {
        JobDataMap data = new JobDataMap();
        data.put(QuartzKeys.DATA_SCHEDULE_ID, scheduleId.toString());

        JobExecutionContext ctx = mock(JobExecutionContext.class);
        when(ctx.getMergedJobDataMap()).thenReturn(data);
        when(ctx.getFireTime()).thenReturn(Date.from(firedAt));
        return ctx;
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(target, value);
    }
}
