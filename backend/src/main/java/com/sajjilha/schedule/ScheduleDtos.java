package com.sajjilha.schedule;

import com.sajjilha.course.CourseDtos;
import com.sajjilha.course.SectionStatus;
import com.sajjilha.plan.PlanDtos;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.time.Instant;
import java.util.List;

public final class ScheduleDtos {
    private ScheduleDtos() {
    }

    public record GenerateRequest(@Valid PlanDtos.PreferencesRequest preferences,
                                  @Size(max = 12) List<Long> courseIds,
                                  @Min(1) @Max(50) Integer limit) {
    }

    public record ReasonDto(String code, String message) {
    }

    public record DiagnosticsDto(boolean truncated, List<ReasonDto> reasons) {
    }

    public record StatsDto(int creditHours, int courseCount, List<DayOfWeek> daysUsed, Integer earliestStart,
                           Integer latestEnd, int classMinutes, int totalGapMinutes, int longestGapMinutes) {
    }

    public record ScoreComponentDto(String factor, double points, int maxPoints, String explanation) {
    }

    public record ScoreDto(int total, List<ScoreComponentDto> components) {
    }

    public record ScheduleSectionDto(Long sectionId, Long courseId, String courseCode, String courseName,
                                     int creditHours, String sectionNumber, String crn, String instructor,
                                     SectionStatus status, List<CourseDtos.MeetingResponse> meetings) {
    }

    public record GeneratedScheduleDto(int rank, String signature, ScoreDto score, StatsDto stats,
                                       List<ScheduleSectionDto> sections) {
    }

    public record GenerateResponse(int totalValid, int returned, DiagnosticsDto diagnostics,
                                   List<GeneratedScheduleDto> schedules) {
    }

    public record PreviewResponse(int matchingSchedules, boolean truncated, List<ReasonDto> reasons) {
    }

    public record SaveScheduleRequest(
            @NotBlank(message = "{validation.required}") @Size(max = 60, message = "{validation.tooLong}") String label,
            @NotEmpty(message = "{validation.required}") @Size(max = 12) List<Long> sectionIds,
            boolean select) {
    }

    public record SavedScheduleDto(Long id, Long planId, String label, String kind, boolean selected,
                                   Instant createdAt, ScoreDto score, StatsDto stats,
                                   List<ScheduleSectionDto> sections) {
    }
}
