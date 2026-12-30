package com.sajjilha.plan;

import com.sajjilha.engine.Week;
import com.sajjilha.engine.model.SchedulePreferences;

public final class PlanMapper {
    private PlanMapper() {
    }

    public static PlanDtos.PlanResponse toResponse(Plan p, long courseCount) {
        return new PlanDtos.PlanResponse(p.getId(), p.getName(), p.getUniversity(), p.getTerm(),
                Week.sorted(p.getWorkingDays(), p.getWorkingDays()),
                toPreferences(p), courseCount, p.isSample(), p.getCreatedAt(), p.getUpdatedAt());
    }

    public static PlanDtos.PreferencesResponse toPreferences(Plan p) {
        return new PlanDtos.PreferencesResponse(p.getPreferredStart(), p.getPreferredEnd(),
                Week.sorted(p.getDaysOff(), p.getWorkingDays()), p.isStrictTimeWindow());
    }

    public static SchedulePreferences toEngine(Plan p) {
        return new SchedulePreferences(p.getWorkingDays(), p.getPreferredStart(), p.getPreferredEnd(),
                p.getDaysOff(), null, false, p.isStrictTimeWindow());
    }

    public static SchedulePreferences toEngine(Plan p, PlanDtos.PreferencesRequest r) {
        return new SchedulePreferences(p.getWorkingDays(), r.preferredStart(), r.preferredEnd(),
                r.daysOff(), null, false, r.strictTimeWindow());
    }
}
