package com.scheduler.scheduling.domain.repository;

import com.scheduler.scheduling.domain.model.ScheduleRun;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ScheduleRunRepository extends JpaRepository<ScheduleRun, UUID> {

    Page<ScheduleRun> findByScheduleIdOrderByFiredAtDesc(UUID scheduleId, Pageable pageable);
}
