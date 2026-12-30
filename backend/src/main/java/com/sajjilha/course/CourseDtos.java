package com.sajjilha.course;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.util.List;

public final class CourseDtos {
    private CourseDtos() {
    }

    public record CourseRequest(
            @NotBlank(message = "{validation.required}") @Size(max = 20, message = "{validation.tooLong}")
            @Pattern(regexp = "^[\\p{L}\\p{N} _.\\-]+$", message = "{validation.courseCode}") String code,
            @NotBlank(message = "{validation.required}") @Size(max = 150, message = "{validation.tooLong}") String name,
            @NotNull(message = "{validation.required}") @Min(value = 0, message = "{validation.credits}")
            @Max(value = 12, message = "{validation.credits}") Integer creditHours,
            @NotNull(message = "{validation.required}") @Size(min = 1, max = 40, message = "{validation.sectionCount}")
            List<@Valid SectionRequest> sections) {
    }

    public record SectionRequest(
            Long id,
            @NotBlank(message = "{validation.required}") @Size(max = 20, message = "{validation.tooLong}") String sectionNumber,
            @Size(max = 20, message = "{validation.tooLong}") @Pattern(regexp = "^[A-Za-z0-9\\-]*$", message = "{validation.crn}") String crn,
            @Size(max = 100, message = "{validation.tooLong}") String instructor,
            SectionStatus status,
            @NotNull(message = "{validation.required}") @Size(max = 10, message = "{validation.meetingCount}")
            List<@Valid MeetingRequest> meetings) {
    }

    public record MeetingRequest(
            @NotNull(message = "{validation.required}") DayOfWeek day,
            @NotNull(message = "{validation.required}") @Min(value = 0, message = "{validation.time}")
            @Max(value = 1439, message = "{validation.time}") Integer startMinute,
            @NotNull(message = "{validation.required}") @Min(value = 1, message = "{validation.time}")
            @Max(value = 1440, message = "{validation.time}") Integer endMinute,
            @Size(max = 60, message = "{validation.tooLong}") String location) {
        @AssertTrue(message = "{validation.meetingOrder}")
        public boolean isOrdered() {
            return startMinute == null || endMinute == null || startMinute < endMinute;
        }
    }

    public record PicksRequest(Long pickedSectionId,
                               @NotNull(message = "{validation.required}") @Size(max = 20) List<Long> backupSectionIds) {
    }

    public record IncludedRequest(@NotNull(message = "{validation.required}") Boolean included) {
    }

    public record SectionStatusRequest(@NotNull(message = "{validation.required}") SectionStatus status) {
    }

    public record MeetingResponse(DayOfWeek day, int startMinute, int endMinute, String location) {
    }

    public record SectionResponse(Long id, String sectionNumber, String crn, String instructor, SectionStatus status,
                                  List<MeetingResponse> meetings, Integer pickRank) {
    }

    public record CourseResponse(Long id, Long planId, String code, String name, int creditHours, boolean included,
                                 List<SectionResponse> sections) {
    }
}
