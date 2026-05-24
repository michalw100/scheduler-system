package com.scheduler.common.error;

import java.util.List;

public class ValidationException extends RuntimeException {

    private final List<ApiError.FieldViolation> violations;

    public ValidationException(String message) {
        super(message);
        this.violations = List.of();
    }

    public ValidationException(String message, List<ApiError.FieldViolation> violations) {
        super(message);
        this.violations = violations == null ? List.of() : violations;
    }

    public List<ApiError.FieldViolation> getViolations() {
        return violations;
    }
}
