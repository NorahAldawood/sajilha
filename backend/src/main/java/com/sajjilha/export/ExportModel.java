package com.sajjilha.export;

import com.sajjilha.schedule.ScheduleDtos;

import java.time.DayOfWeek;
import java.util.List;
import java.util.function.Function;

public record ExportModel(
        String title,
        String planName,
        String term,
        boolean rtl,
        List<ScheduleDtos.ScheduleSectionDto> sections,
        int totalCredits,
        Function<String, String> labels,
        Function<DayOfWeek, String> days) {
    public String label(String key) {
        return labels.apply(key);
    }

    public static String time(int minute) {
        return String.format("%02d:%02d", minute / 60, minute % 60);
    }
}
