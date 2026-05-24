package com.scheduler.scheduling.domain.service;

import com.scheduler.scheduling.domain.model.Schedule;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface SchedulingGateway {

    void schedule(Schedule schedule);

    void reschedule(Schedule schedule);

    void unschedule(UUID scheduleId);

    void pause(UUID scheduleId);

    void resume(UUID scheduleId);

    void triggerNow(UUID scheduleId);

    Optional<Instant> nextFireTime(UUID scheduleId);
}
