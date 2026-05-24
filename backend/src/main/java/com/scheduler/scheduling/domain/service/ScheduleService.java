package com.scheduler.scheduling.domain.service;

import com.scheduler.scheduling.domain.model.Schedule;
import com.scheduler.scheduling.domain.model.ScheduleStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.UUID;

public interface ScheduleService {

    Schedule create(Schedule schedule);

    Schedule update(UUID id, Schedule changes);

    void delete(UUID id);

    Schedule get(UUID id);

    Page<Schedule> list(String taskTypeId, ScheduleStatus status, Pageable pageable);

    Schedule pause(UUID id);

    Schedule resume(UUID id);

    void triggerNow(UUID id);

    Instant nextFireTime(UUID id);
}
