package com.sajjilha.engine.model;

import java.util.List;
import java.util.Objects;

public record CourseRequest(long courseId, String code, int creditHours, List<SectionOption> sections) {
    public CourseRequest {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(sections, "sections");
        if (creditHours < 0) {
            throw new IllegalArgumentException("creditHours must not be negative");
        }
        sections = List.copyOf(sections);
    }
}
