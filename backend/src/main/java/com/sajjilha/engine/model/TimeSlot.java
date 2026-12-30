package com.sajjilha.engine.model;

import java.time.DayOfWeek;
import java.util.Objects;

public record TimeSlot(DayOfWeek day, int startMinute, int endMinute) {
    public static final int MINUTES_PER_DAY = 24 * 60;

    public TimeSlot {
        Objects.requireNonNull(day, "day");
        if (startMinute < 0 || endMinute > MINUTES_PER_DAY) {
            throw new IllegalArgumentException("Time must be within one day: " + startMinute + "-" + endMinute);
        }
        if (startMinute >= endMinute) {
            throw new IllegalArgumentException("Start must be before end: " + startMinute + "-" + endMinute);
        }
    }

    public boolean overlaps(TimeSlot other) {
        return day == other.day && startMinute < other.endMinute && other.startMinute < endMinute;
    }

    public int durationMinutes() {
        return endMinute - startMinute;
    }
}
