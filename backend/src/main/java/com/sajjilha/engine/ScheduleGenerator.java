package com.sajjilha.engine;

import com.sajjilha.engine.model.CourseRequest;
import com.sajjilha.engine.model.Placement;
import com.sajjilha.engine.model.Reason;
import com.sajjilha.engine.model.SchedulePreferences;
import com.sajjilha.engine.model.SectionOption;
import com.sajjilha.engine.model.TimeSlot;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class ScheduleGenerator {
    public GenerationResult generate(List<CourseRequest> courses, SchedulePreferences prefs, GenerationLimits limits) {
        if (courses.isEmpty()) {
            return new GenerationResult(List.of(), false, List.of(Reason.of("NO_COURSES")));
        }
        if (courses.size() > limits.maxCourses()) {
            throw new EngineLimitException(Reason.of("TOO_MANY_COURSES", courses.size(), limits.maxCourses()));
        }

        // 1. keep only the sections she can take
        List<List<SectionOption>> usable = new ArrayList<>();
        List<Reason> problems = new ArrayList<>();
        for (CourseRequest course : courses) {
            List<SectionOption> ok = new ArrayList<>();
            int closed = 0;
            int onDayOff = 0;
            int outsideHours = 0;
            for (SectionOption s : course.sections()) {
                if (!s.open()) {
                    closed++;
                } else if (prefs.strictDaysOff() && touchesDayOff(s, prefs.daysOffWithinWeek())) {
                    onDayOff++;
                } else if (prefs.strictTimeWindow() && prefs.hasTimeWindow() && outsideWindow(s, prefs)) {
                    outsideHours++;
                } else {
                    ok.add(s);
                }
            }
            if (course.sections().isEmpty()) {
                problems.add(Reason.of("COURSE_HAS_NO_SECTIONS", course.code()));
            } else if (ok.isEmpty()) {
                problems.add(Reason.of("COURSE_NO_ELIGIBLE_SECTION", course.code(), closed, onDayOff, outsideHours));
            }
            usable.add(ok);
        }
        if (!problems.isEmpty()) {
            return new GenerationResult(List.of(), false, problems);
        }

        // 2. try every combination
        Search search = new Search(courses, usable, limits);
        search.next(0);

        // 3. explain an empty or cut-short result
        List<Reason> reasons = new ArrayList<>();
        if (search.results.isEmpty()) {
            reasons.addAll(alwaysConflicting(courses, usable));
            if (reasons.isEmpty()) {
                reasons.add(Reason.of("NO_CONFLICT_FREE_COMBINATION"));
            }
        }
        if (search.stopReason != null) {
            reasons.add(Reason.of(search.stopReason, search.results.size()));
        }
        return new GenerationResult(search.results, search.stopReason != null, reasons);
    }

    private static class Search {
        final List<CourseRequest> courses;
        final List<List<SectionOption>> usable;
        final GenerationLimits limits;
        final long startedAt = System.currentTimeMillis();
        final List<SectionOption> picked = new ArrayList<>();
        final List<List<Placement>> results = new ArrayList<>();
        String stopReason;

        Search(List<CourseRequest> courses, List<List<SectionOption>> usable, GenerationLimits limits) {
            this.courses = courses;
            this.usable = usable;
            this.limits = limits;
        }

        void next(int courseIndex) {
            if (stopReason != null) {
                return;
            }
            if (courseIndex == courses.size()) {
                List<Placement> schedule = new ArrayList<>();
                for (int i = 0; i < picked.size(); i++) {
                    schedule.add(new Placement(courses.get(i), picked.get(i)));
                }
                results.add(schedule);
                if (results.size() >= limits.maxResults()) {
                    stopReason = "RESULT_LIMIT";
                } else if (System.currentTimeMillis() - startedAt > limits.maxMillis()) {
                    stopReason = "TIME_LIMIT";
                }
                return;
            }
            for (SectionOption section : usable.get(courseIndex)) {
                if (clashesWithPicked(section)) {
                    continue;
                }
                picked.add(section);
                next(courseIndex + 1);
                picked.remove(picked.size() - 1);
            }
        }

        boolean clashesWithPicked(SectionOption section) {
            for (SectionOption p : picked) {
                if (section.conflictsWith(p)) {
                    return true;
                }
            }
            return false;
        }
    }

    private static List<Reason> alwaysConflicting(List<CourseRequest> courses, List<List<SectionOption>> usable) {
        List<Reason> reasons = new ArrayList<>();
        for (int a = 0; a < courses.size(); a++) {
            for (int b = a + 1; b < courses.size(); b++) {
                boolean always = true;
                for (SectionOption x : usable.get(a)) {
                    for (SectionOption y : usable.get(b)) {
                        if (!x.conflictsWith(y)) {
                            always = false;
                        }
                    }
                }
                if (always) {
                    reasons.add(Reason.of("COURSES_ALWAYS_CONFLICT", courses.get(a).code(), courses.get(b).code()));
                }
            }
        }
        return reasons;
    }

    static boolean touchesDayOff(SectionOption s, Set<DayOfWeek> daysOff) {
        for (TimeSlot t : s.slots()) {
            if (daysOff.contains(t.day())) {
                return true;
            }
        }
        return false;
    }

    static boolean outsideWindow(SectionOption s, SchedulePreferences prefs) {
        for (TimeSlot t : s.slots()) {
            if (t.startMinute() < prefs.windowStart() || t.endMinute() > prefs.windowEnd()) {
                return true;
            }
        }
        return false;
    }
}
