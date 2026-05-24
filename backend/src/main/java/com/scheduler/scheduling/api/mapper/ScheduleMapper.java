package com.scheduler.scheduling.api.mapper;

import com.scheduler.scheduling.api.dto.SaveScheduleRequest;
import com.scheduler.scheduling.api.dto.ScheduleDto;
import com.scheduler.scheduling.api.dto.ScheduleRunDto;
import com.scheduler.scheduling.domain.model.Schedule;
import com.scheduler.scheduling.domain.model.ScheduleRun;
import com.scheduler.scheduling.domain.model.ScheduleStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Component
public class ScheduleMapper {

    public Schedule toDomain(SaveScheduleRequest req) {
        Schedule s = new Schedule();
        s.setName(req.name());
        s.setDescription(req.description());
        s.setTaskTypeId(req.taskTypeId());
        s.setType(req.type());
        s.setOneTimeAt(req.oneTimeAt());
        s.setIntervalSeconds(req.intervalSeconds());
        s.setWeeklyDays(req.weeklyDays());
        s.setWeeklyTime(req.weeklyTime());
        s.setCronExpression(req.cronExpression());
        s.setTimezone(req.timezone() == null || req.timezone().isBlank() ? "UTC" : req.timezone());
        s.setStartAt(req.startAt());
        s.setEndAt(req.endAt());
        s.setEnabled(req.enabled() == null || req.enabled());
        s.setStatus(ScheduleStatus.ACTIVE);
        s.setParameters(req.parameters() == null ? new HashMap<>() : new HashMap<>(req.parameters()));
        return s;
    }

    public ScheduleDto toDto(Schedule s, Instant nextFireTime) {
        return ScheduleDto.builder()
                .id(s.getId())
                .name(s.getName())
                .description(s.getDescription())
                .taskTypeId(s.getTaskTypeId())
                .type(s.getType())
                .oneTimeAt(s.getOneTimeAt())
                .intervalSeconds(s.getIntervalSeconds())
                .weeklyDays(s.getWeeklyDays())
                .weeklyTime(s.getWeeklyTime())
                .cronExpression(s.getCronExpression())
                .timezone(s.getTimezone())
                .startAt(s.getStartAt())
                .endAt(s.getEndAt())
                .enabled(s.isEnabled())
                .status(s.getStatus())
                .parameters(Map.copyOf(s.getParameters()))
                .nextFireTime(nextFireTime)
                .createdAt(s.getCreatedAt())
                .updatedAt(s.getUpdatedAt())
                .build();
    }

    public ScheduleRunDto toDto(ScheduleRun r) {
        return ScheduleRunDto.builder()
                .id(r.getId())
                .scheduleId(r.getScheduleId())
                .firedAt(r.getFiredAt())
                .finishedAt(r.getFinishedAt())
                .outcome(r.getOutcome())
                .message(r.getMessage())
                .build();
    }
}
