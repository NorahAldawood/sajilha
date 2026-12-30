package com.sajjilha.engine;

public record GenerationLimits(int maxCourses, int maxResults, long maxMillis) {
    public static final GenerationLimits DEFAULT = new GenerationLimits(12, 20_000, 3_000);

    public GenerationLimits {
        if (maxCourses < 1 || maxResults < 1 || maxMillis < 1) {
            throw new IllegalArgumentException("Limits must be positive");
        }
    }
}
