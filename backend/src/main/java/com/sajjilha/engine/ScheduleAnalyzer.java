package com.sajjilha.engine;

import com.sajjilha.engine.model.Placement;
import com.sajjilha.engine.model.TimeSlot;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ScheduleAnalyzer {
    public ScheduleStats analyze(List<Placement> schedule, Set<DayOfWeek> workingDays) {
        int credits = 0;
        Set<Long> courseIds = new HashSet<>();
        Map<DayOfWeek, List<TimeSlot>> byDay = new EnumMap<>(DayOfWeek.class);

        for (Placement p : schedule) {
            if (courseIds.add(p.course().courseId())) {
                credits += p.course().creditHours();
            }
            for (TimeSlot slot : p.section().slots()) {
                byDay.computeIfAbsent(slot.day(), d -> new ArrayList<>()).add(slot);
            }
        }

        Map<DayOfWeek, ScheduleStats.DayStats> perDay = new LinkedHashMap<>();
        Integer earliest = null;
        Integer latest = null;
        int classMinutes = 0;
        int totalGap = 0;
        int longestGap = 0;

        for (DayOfWeek day : Week.sorted(byDay.keySet(), workingDays)) {
            List<TimeSlot> slots = byDay.get(day);
            slots.sort(Comparator.comparingInt(TimeSlot::startMinute).thenComparingInt(TimeSlot::endMinute));

            int first = slots.get(0).startMinute();
            int busyUntil = slots.get(0).endMinute();
            int dayClass = 0;
            int dayGap = 0;
            List<Integer> gaps = new ArrayList<>();
            for (TimeSlot s : slots) {
                dayClass += s.durationMinutes();
                if (s.startMinute() > busyUntil) {
                    int gap = s.startMinute() - busyUntil;
                    gaps.add(gap);
                    dayGap += gap;
                    longestGap = Math.max(longestGap, gap);
                }
                busyUntil = Math.max(busyUntil, s.endMinute());
            }
            perDay.put(day, new ScheduleStats.DayStats(first, busyUntil, dayClass, dayGap, gaps));
            earliest = earliest == null ? first : Math.min(earliest, first);
            latest = latest == null ? busyUntil : Math.max(latest, busyUntil);
            classMinutes += dayClass;
            totalGap += dayGap;
        }

        return new ScheduleStats(credits, courseIds.size(), List.copyOf(perDay.keySet()),
                earliest, latest, classMinutes, totalGap, longestGap, perDay);
    }
}
