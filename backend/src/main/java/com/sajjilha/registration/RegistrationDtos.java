package com.sajjilha.registration;

import com.sajjilha.course.CourseDtos;
import com.sajjilha.schedule.ScheduleDtos;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public final class RegistrationDtos {
    private RegistrationDtos() {
    }

    public record ItemDto(Long id, int position, String status, Long courseId, String courseCode, String courseName,
                          int creditHours, Long plannedSectionId, String plannedSectionNumber, String plannedCrn,
                          Long finalSectionId, String finalSectionNumber, String finalCrn, String alternativeTier,
                          List<CourseDtos.MeetingResponse> meetings) {
    }

    public record ProgressDto(int total, int registered, int skipped, int remaining, int registeredCredits,
                              int plannedCredits) {
    }

    public record SessionDto(Long id, Long planId, Long scheduleId, String status, Instant startedAt,
                             Instant completedAt, Long currentItemId, ProgressDto progress, List<ItemDto> items) {
    }

    public record CandidateDto(ScheduleDtos.ScheduleSectionDto section, String tier, List<String> reasons,
                               List<String> affectedCourses, int score,
                               Integer backupRank) {
    }

    public record RejectedDto(String sectionNumber, String crn, String reason) {
    }

    public record AlternativesDto(Long itemId, String courseCode, String tier, String summary,
                                  CandidateDto recommended, List<CandidateDto> candidates, List<RejectedDto> rejected) {
    }

    public record AcceptAlternativeRequest(@NotNull(message = "{validation.required}") Long sectionId) {
    }

    public record CourseOutcomeDto(String courseCode, String courseName, int creditHours, String status,
                                   String plannedSectionNumber, String finalSectionNumber, String finalCrn,
                                   String alternativeTier, boolean changedFromPlan) {
    }

    public record SummaryDto(Long sessionId, String status, ProgressDto progress, int alternativesUsed,
                             int alternativesP1, int alternativesP2, ScheduleDtos.StatsDto finalStats,
                             List<CourseOutcomeDto> courses, Long finalScheduleId) {
    }
}
