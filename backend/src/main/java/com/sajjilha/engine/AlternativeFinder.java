package com.sajjilha.engine;

import com.sajjilha.engine.model.CourseRequest;
import com.sajjilha.engine.model.Placement;
import com.sajjilha.engine.model.Reason;
import com.sajjilha.engine.model.SchedulePreferences;
import com.sajjilha.engine.model.SectionOption;
import com.sajjilha.engine.model.TimeSlot;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public final class AlternativeFinder {
    public enum Tier { P1, P2, P3 }

    public record Candidate(SectionOption section, Tier tier, List<Reason> reasons, List<String> affectedPlannedCourses,
                            ScheduleStats resultingStats, int score) {
        public Candidate {
            reasons = List.copyOf(reasons);
            affectedPlannedCourses = List.copyOf(affectedPlannedCourses);
        }
    }

    public record Rejected(SectionOption section, Reason reason) {
    }

    public record Result(Tier tier, Candidate recommended, List<Candidate> candidates, List<Rejected> rejected,
                         Reason summary) {
        public Result {
            candidates = List.copyOf(candidates);
            rejected = List.copyOf(rejected);
        }
    }

    private final ScheduleAnalyzer analyzer;
    private final PreferenceScorer scorer;

    public AlternativeFinder(ScheduleAnalyzer analyzer, PreferenceScorer scorer) {
        this.analyzer = analyzer;
        this.scorer = scorer;
    }

    public Result find(CourseRequest course, long unavailableSectionId, List<Placement> registered,
                       List<Placement> stillPlanned, SchedulePreferences prefs) {
        List<Candidate> candidates = new ArrayList<>();
        List<Rejected> rejected = new ArrayList<>();
        int closedCount = 0;
        int conflictCount = 0;

        for (SectionOption section : course.sections()) {
            if (section.id() == unavailableSectionId) {
                rejected.add(new Rejected(section, Reason.of("ALT_ORIGINAL_UNAVAILABLE", section.sectionNumber())));
                continue;
            }
            if (!section.open()) {
                closedCount++;
                rejected.add(new Rejected(section, Reason.of("ALT_SECTION_CLOSED", section.sectionNumber())));
                continue;
            }
            Placement clash = firstClash(section, registered);
            if (clash != null) {
                conflictCount++;
                rejected.add(new Rejected(section, Reason.of("ALT_CONFLICTS_WITH_REGISTERED",
                        section.sectionNumber(), clash.course().code(), clash.section().sectionNumber())));
                continue;
            }
            candidates.add(evaluate(course, section, registered, stillPlanned, prefs));
        }

        candidates.sort(Comparator
                .comparing((Candidate c) -> c.tier())
                .thenComparingInt(c -> c.affectedPlannedCourses().size())
                .thenComparingInt(c -> c.tier() == Tier.P2 ? c.resultingStats().totalGapMinutes() : 0)
                .thenComparingInt(c -> -c.score())
                .thenComparingInt(c -> c.resultingStats().totalGapMinutes())
                .thenComparing(c -> c.section().sectionNumber())
                .thenComparingLong(c -> c.section().id()));

        if (candidates.isEmpty()) {
            Reason why = closedCount == 0 && conflictCount == 0
                    ? Reason.of("ALT_NO_OTHER_SECTION", course.code())   // the course has a single section
                    : Reason.of("ALT_NONE_AVAILABLE", course.code(), closedCount, conflictCount);
            return new Result(Tier.P3, null, List.of(), rejected, why);
        }
        Candidate best = candidates.get(0);
        Reason summary = best.tier() == Tier.P1
                ? Reason.of("ALT_P1_FOUND", course.code(), best.section().sectionNumber())
                : Reason.of("ALT_P2_FOUND", course.code(), best.section().sectionNumber());
        return new Result(best.tier(), best, candidates, rejected, summary);
    }

    private Candidate evaluate(CourseRequest course, SectionOption section, List<Placement> registered,
                               List<Placement> stillPlanned, SchedulePreferences prefs) {
        List<Reason> reasons = new ArrayList<>();
        Set<DayOfWeek> daysOff = prefs.daysOffWithinWeek();
        for (TimeSlot slot : section.slots()) {
            if (daysOff.contains(slot.day())) {
                reasons.add(Reason.of("ALT_ON_DAY_OFF", slot.day().name()));
                break;
            }
        }
        if (prefs.hasTimeWindow() && ScheduleGenerator.outsideWindow(section, prefs)) {
            reasons.add(Reason.of("ALT_OUTSIDE_TIME_WINDOW"));
        }
        Tier tier = reasons.isEmpty() ? Tier.P1 : Tier.P2;
        reasons.add(0, Reason.of("ALT_NO_CONFLICT_WITH_REGISTERED", section.sectionNumber()));

        List<String> affected = new ArrayList<>();
        List<Placement> resulting = new ArrayList<>(registered);
        Placement candidatePlacement = new Placement(course, section);
        resulting.add(candidatePlacement);
        for (Placement planned : stillPlanned) {
            if (planned.section().conflictsWith(section)) {
                affected.add(planned.course().code());
                reasons.add(Reason.of("ALT_AFFECTS_PLANNED", planned.course().code(), planned.section().sectionNumber()));
            } else {
                resulting.add(planned);
            }
        }
        ScheduleStats stats = analyzer.analyze(resulting, prefs.workingDays());
        int score = scorer.score(resulting, stats, prefs).total();
        return new Candidate(section, tier, reasons, affected, stats, score);
    }

    private static Placement firstClash(SectionOption section, List<Placement> registered) {
        for (Placement p : registered) {
            if (p.section().conflictsWith(section)) {
                return p;
            }
        }
        return null;
    }
}
