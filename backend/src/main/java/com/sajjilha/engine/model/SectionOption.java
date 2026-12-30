package com.sajjilha.engine.model;

import java.util.List;
import java.util.Objects;

public record SectionOption(long id, long courseId, String sectionNumber, String crn, boolean open, List<TimeSlot> slots) {
    public SectionOption {
        Objects.requireNonNull(slots, "slots");
        slots = List.copyOf(slots);
    }

    public boolean conflictsWith(SectionOption other) {
        for (TimeSlot a : slots) {
            for (TimeSlot b : other.slots) {
                if (a.overlaps(b)) {
                    return true;
                }
            }
        }
        return false;
    }
}
