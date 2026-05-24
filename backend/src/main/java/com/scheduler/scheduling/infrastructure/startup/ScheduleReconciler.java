package com.scheduler.scheduling.infrastructure.startup;

import com.scheduler.scheduling.domain.model.Schedule;
import com.scheduler.scheduling.domain.model.ScheduleStatus;
import com.scheduler.scheduling.domain.repository.ScheduleRepository;
import com.scheduler.scheduling.domain.service.SchedulingGateway;
import com.scheduler.scheduling.infrastructure.quartz.QuartzKeys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ScheduleReconciler {

    private final ScheduleRepository scheduleRepository;
    private final SchedulingGateway schedulingGateway;
    private final Scheduler quartzScheduler;

    @EventListener(ApplicationReadyEvent.class)
    public void reconcile() {
        List<Schedule> active = scheduleRepository.findByEnabledTrueAndStatusIn(
                List.of(ScheduleStatus.ACTIVE, ScheduleStatus.PAUSED));
        log.info("Reconciling {} active schedules with Quartz", active.size());
        for (Schedule s : active) {
            try {
                boolean exists = quartzScheduler.checkExists(QuartzKeys.jobKey(s.getId()));
                if (!exists) {
                    log.info("Re-scheduling missing job for schedule {}", s.getId());
                    schedulingGateway.schedule(s);
                }
                if (s.getStatus() == ScheduleStatus.PAUSED) {
                    schedulingGateway.pause(s.getId());
                }
            } catch (SchedulerException e) {
                log.error("Reconcile failed for schedule {}", s.getId(), e);
            }
        }
    }
}
