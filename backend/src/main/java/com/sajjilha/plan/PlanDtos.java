package com.sajjilha.plan;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public final class PlanDtos {
    private PlanDtos() {
    }

    public record PlanRequest(
            @NotBlank(message = "{validation.required}") @Size(max = 100, message = "{validation.tooLong}") String name,
            @Size(max = 150, message = "{validation.tooLong}") String university,
            @Size(max = 60, message = "{validation.tooLong}") String term,
            @NotEmpty(message = "{validation.workingDays}") Set<DayOfWeek> workingDays) {
    }

    public record PreferencesRequest(
            @Min(value = 0, message = "{validation.time}") @Max(value = 1440, message = "{validation.time}") Integer preferredStart,
            @Min(value = 0, message = "{validation.time}") @Max(value = 1440, message = "{validation.time}") Integer preferredEnd,
            Set<DayOfWeek> daysOff,
            boolean strictTimeWindow) {
        @AssertTrue(message = "{validation.timeWindow}")
        public boolean isWindowValid() {
            return preferredStart == null || preferredEnd == null || preferredStart < preferredEnd;
        }
    }

    public record PreferencesResponse(Integer preferredStart, Integer preferredEnd, List<DayOfWeek> daysOff,
                                      boolean strictTimeWindow) {
    }

    public record PlanResponse(Long id, String name, String university, String term, List<DayOfWeek> workingDays,
                               PreferencesResponse preferences,
                               long courseCount, boolean sample, Instant createdAt, Instant updatedAt) {
    }
}
