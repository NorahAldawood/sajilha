package com.sajjilha.engine;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public final class Week {
    private Week() {
    }

    public static DayOfWeek firstDay(Set<DayOfWeek> workingDays) {
        if (workingDays.contains(DayOfWeek.SATURDAY)) {
            return DayOfWeek.SATURDAY;
        }
        if (workingDays.contains(DayOfWeek.SUNDAY)) {
            return DayOfWeek.SUNDAY;
        }
        return DayOfWeek.MONDAY;
    }

    public static List<DayOfWeek> sorted(Collection<DayOfWeek> days, Set<DayOfWeek> workingDays) {
        DayOfWeek first = firstDay(workingDays);
        List<DayOfWeek> result = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            DayOfWeek d = first.plus(i);
            if (days.contains(d)) {
                result.add(d);
            }
        }
        return result;
    }
}
