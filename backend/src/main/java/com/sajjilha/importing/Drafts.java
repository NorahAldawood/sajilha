package com.sajjilha.importing;

import com.sajjilha.course.SectionStatus;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Map;

public final class Drafts {
    private Drafts() {
    }

    public record MeetingDraft(DayOfWeek day, int startMinute, int endMinute, String location) {
    }

    public record SectionDraft(String sectionNumber, String crn, String instructor, SectionStatus status,
                               List<MeetingDraft> meetings, Map<String, Double> fieldConfidence,
                               List<String> missingFields, String sourceText) {
    }

    public record CourseDraft(String code, String name, Integer creditHours, List<SectionDraft> sections,
                              Map<String, Double> fieldConfidence, List<String> missingFields, boolean complete) {
    }
}
