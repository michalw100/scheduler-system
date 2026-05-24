package com.scheduler.scheduling.domain.repository;

import com.scheduler.scheduling.domain.model.Schedule;
import com.scheduler.scheduling.domain.model.ScheduleStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ScheduleRepository extends JpaRepository<Schedule, UUID> {

    Page<Schedule> findAll(Pageable pageable);

    Page<Schedule> findByTaskTypeId(String taskTypeId, Pageable pageable);

    Page<Schedule> findByStatus(ScheduleStatus status, Pageable pageable);

    Page<Schedule> findByTaskTypeIdAndStatus(String taskTypeId, ScheduleStatus status, Pageable pageable);

    Optional<Schedule> findById(UUID id);

    List<Schedule> findByEnabledTrueAndStatusIn(List<ScheduleStatus> statuses);
}
