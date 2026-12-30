package com.sajjilha.engine;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Map;

public record ScheduleStats(
        int creditHours,
        int courseCount,
        List<DayOfWeek> daysUsed,
        Integer earliestStart,
        Integer latestEnd,
        int classMinutes,
        int totalGapMinutes,
        int longestGapMinutes,
        Map<DayOfWeek, DayStats> perDay) {
    public ScheduleStats {
        daysUsed = List.copyOf(daysUsed);
        perDay = Map.copyOf(perDay);
    }

    public record DayStats(int firstStart, int lastEnd, int classMinutes, int gapMinutes, List<Integer> gaps) {
        public DayStats {
            gaps = List.copyOf(gaps);
        }
    }
}
