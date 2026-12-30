package com.sajjilha.common;

import java.time.Instant;
import java.util.List;

public record ApiError(Instant timestamp, int status, String code, String message, String path,
                       List<FieldError> fieldErrors, String traceId) {
    public record FieldError(String field, String message) {
    }
}
