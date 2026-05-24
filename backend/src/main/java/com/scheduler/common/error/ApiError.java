package com.scheduler.common.error;

import lombok.Builder;

import java.time.Instant;
import java.util.List;

@Builder
public record ApiError(
        int status,
        String code,
        String message,
        Instant timestamp,
        List<FieldViolation> errors
) {
    public record FieldViolation(String field, String message) {}
}
