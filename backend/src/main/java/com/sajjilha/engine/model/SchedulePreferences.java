package com.sajjilha.engine.model;

import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.Set;

public record SchedulePreferences(
        Set<DayOfWeek> workingDays,
        Integer preferredStart,
        Integer preferredEnd,
        Set<DayOfWeek> daysOff,
        Integer maxGapMinutes,
        boolean strictDaysOff,
        boolean strictTimeWindow) {
    public static final Set<DayOfWeek> SUNDAY_TO_THURSDAY = Set.of(
            DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY);

    public SchedulePreferences {
        workingDays = (workingDays == null || workingDays.isEmpty())
                ? SUNDAY_TO_THURSDAY : Set.copyOf(workingDays);
        daysOff = daysOff == null ? Set.of() : Set.copyOf(daysOff);
        if (preferredStart != null && preferredEnd != null && preferredStart >= preferredEnd) {
            throw new IllegalArgumentException("preferredStart must be before preferredEnd");
        }
        if (maxGapMinutes != null && maxGapMinutes < 0) {
            throw new IllegalArgumentException("maxGapMinutes must not be negative");
        }
    }

    public static SchedulePreferences none() {
        return new SchedulePreferences(null, null, null, null, null, false, false);
    }

    public boolean hasTimeWindow() {
        return preferredStart != null || preferredEnd != null;
    }

    public int windowStart() {
        return preferredStart == null ? 0 : preferredStart;
    }

    public int windowEnd() {
        return preferredEnd == null ? TimeSlot.MINUTES_PER_DAY : preferredEnd;
    }

    public Set<DayOfWeek> daysOffWithinWeek() {
        Set<DayOfWeek> result = EnumSet.noneOf(DayOfWeek.class);
        for (DayOfWeek d : daysOff) {
            if (workingDays.contains(d)) {
                result.add(d);
            }
        }
        return result;
    }
}
