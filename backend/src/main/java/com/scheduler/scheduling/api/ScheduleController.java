package com.scheduler.scheduling.api;

import com.scheduler.scheduling.api.dto.PagedResponse;
import com.scheduler.scheduling.api.dto.SaveScheduleRequest;
import com.scheduler.scheduling.api.dto.ScheduleDto;
import com.scheduler.scheduling.api.dto.ScheduleRunDto;
import com.scheduler.scheduling.api.mapper.ScheduleMapper;
import com.scheduler.scheduling.domain.model.Schedule;
import com.scheduler.scheduling.domain.model.ScheduleStatus;
import com.scheduler.scheduling.domain.repository.ScheduleRunRepository;
import com.scheduler.scheduling.domain.service.ScheduleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/schedules")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;
    private final ScheduleRunRepository runRepository;
    private final ScheduleMapper mapper;

    @GetMapping
    public PagedResponse<ScheduleDto> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String taskTypeId,
            @RequestParam(required = false) ScheduleStatus status
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        var pageResult = scheduleService.list(taskTypeId, status, pageable);
        return PagedResponse.of(pageResult, s -> mapper.toDto(s, scheduleService.nextFireTime(s.getId())));
    }

    @GetMapping("/{id}")
    public ScheduleDto get(@PathVariable UUID id) {
        Schedule s = scheduleService.get(id);
        return mapper.toDto(s, scheduleService.nextFireTime(id));
    }

    @PostMapping
    public ResponseEntity<ScheduleDto> create(@Valid @RequestBody SaveScheduleRequest req) {
        Schedule created = scheduleService.create(mapper.toDomain(req));
        ScheduleDto body = mapper.toDto(created, scheduleService.nextFireTime(created.getId()));
        return ResponseEntity.created(URI.create("/api/schedules/" + created.getId())).body(body);
    }

    @PutMapping("/{id}")
    public ScheduleDto update(@PathVariable UUID id, @Valid @RequestBody SaveScheduleRequest req) {
        Schedule updated = scheduleService.update(id, mapper.toDomain(req));
        return mapper.toDto(updated, scheduleService.nextFireTime(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        scheduleService.delete(id);
    }

    @PostMapping("/{id}/pause")
    public ScheduleDto pause(@PathVariable UUID id) {
        Schedule s = scheduleService.pause(id);
        return mapper.toDto(s, scheduleService.nextFireTime(id));
    }

    @PostMapping("/{id}/resume")
    public ScheduleDto resume(@PathVariable UUID id) {
        Schedule s = scheduleService.resume(id);
        return mapper.toDto(s, scheduleService.nextFireTime(id));
    }

    @PostMapping("/{id}/trigger")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void trigger(@PathVariable UUID id) {
        scheduleService.triggerNow(id);
    }

    @GetMapping("/{id}/runs")
    public PagedResponse<ScheduleRunDto> runs(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        var pageResult = runRepository.findByScheduleIdOrderByFiredAtDesc(id, pageable);
        return PagedResponse.of(pageResult, mapper::toDto);
    }
}
