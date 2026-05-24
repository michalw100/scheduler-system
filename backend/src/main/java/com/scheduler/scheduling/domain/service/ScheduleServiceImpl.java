package com.scheduler.scheduling.domain.service;

import com.scheduler.common.error.ConflictException;
import com.scheduler.common.error.NotFoundException;
import com.scheduler.scheduling.domain.model.Schedule;
import com.scheduler.scheduling.domain.model.ScheduleStatus;
import com.scheduler.scheduling.domain.repository.ScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class ScheduleServiceImpl implements ScheduleService {

    private final ScheduleRepository repository;
    private final ScheduleConfigValidator validator;
    private final SchedulingGateway schedulingGateway;

    @Override
    public Schedule create(Schedule schedule) {
        validator.validate(schedule);
        Schedule saved = repository.save(schedule);
        if (saved.isEnabled() && saved.getStatus() == ScheduleStatus.ACTIVE) {
            schedulingGateway.schedule(saved);
        }
        return saved;
    }

    @Override
    public Schedule update(UUID id, Schedule changes) {
        Schedule existing = requireById(id);
        applyChanges(existing, changes);
        validator.validate(existing);
        Schedule saved = repository.save(existing);
        if (saved.isEnabled()) {
            schedulingGateway.reschedule(saved);
            if (saved.getStatus() == ScheduleStatus.PAUSED) {
                schedulingGateway.pause(saved.getId());
            }
        } else {
            schedulingGateway.unschedule(saved.getId());
        }
        return saved;
    }

    @Override
    public void delete(UUID id) {
        Schedule existing = requireById(id);
        schedulingGateway.unschedule(existing.getId());
        repository.delete(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public Schedule get(UUID id) {
        return requireById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Schedule> list(String taskTypeId, ScheduleStatus status, Pageable pageable) {
        if (taskTypeId != null && status != null) {
            return repository.findByTaskTypeIdAndStatus(taskTypeId, status, pageable);
        }
        if (taskTypeId != null) {
            return repository.findByTaskTypeId(taskTypeId, pageable);
        }
        if (status != null) {
            return repository.findByStatus(status, pageable);
        }
        return repository.findAll(pageable);
    }

    @Override
    public Schedule pause(UUID id) {
        Schedule s = requireById(id);
        if (s.getStatus() != ScheduleStatus.ACTIVE) {
            throw new ConflictException("Can only pause an ACTIVE schedule");
        }
        s.pause();
        Schedule saved = repository.save(s);
        schedulingGateway.pause(id);
        return saved;
    }

    @Override
    public Schedule resume(UUID id) {
        Schedule s = requireById(id);
        if (s.getStatus() != ScheduleStatus.PAUSED) {
            throw new ConflictException("Can only resume a PAUSED schedule");
        }
        s.resume();
        Schedule saved = repository.save(s);
        schedulingGateway.resume(id);
        return saved;
    }

    @Override
    public void triggerNow(UUID id) {
        Schedule s = requireById(id);
        if (s.getStatus() != ScheduleStatus.ACTIVE) {
            throw new ConflictException(
                    "Cannot trigger a schedule in status " + s.getStatus());
        }
        schedulingGateway.triggerNow(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Instant nextFireTime(UUID id) {
        return schedulingGateway.nextFireTime(id).orElse(null);
    }

    private Schedule requireById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Schedule not found: " + id));
    }

    private void applyChanges(Schedule existing, Schedule changes) {
        existing.setName(changes.getName());
        existing.setDescription(changes.getDescription());
        existing.setTaskTypeId(changes.getTaskTypeId());
        existing.setType(changes.getType());
        existing.setOneTimeAt(changes.getOneTimeAt());
        existing.setIntervalSeconds(changes.getIntervalSeconds());
        existing.setWeeklyDays(changes.getWeeklyDays());
        existing.setWeeklyTime(changes.getWeeklyTime());
        existing.setCronExpression(changes.getCronExpression());
        existing.setTimezone(changes.getTimezone());
        existing.setStartAt(changes.getStartAt());
        existing.setEndAt(changes.getEndAt());
        existing.setEnabled(changes.isEnabled());
        existing.setParameters(changes.getParameters());
    }
}
