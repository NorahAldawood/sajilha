package com.sajjilha.engine;

import com.sajjilha.engine.model.Placement;
import com.sajjilha.engine.model.SchedulePreferences;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public final class ScheduleRanker {
    private final ScheduleAnalyzer analyzer;
    private final PreferenceScorer scorer;

    public ScheduleRanker(ScheduleAnalyzer analyzer, PreferenceScorer scorer) {
        this.analyzer = analyzer;
        this.scorer = scorer;
    }

    public record RankedSchedule(int rank, List<Placement> placements, ScheduleStats stats, ScoreBreakdown score,
                                 String signature) {
    }

    private record Scored(List<Placement> placements, ScheduleStats stats, ScoreBreakdown score, String signature) {
    }

    static final Comparator<Scored> ORDER = Comparator
            .comparingInt((Scored s) -> -s.score().total())
            .thenComparingInt(s -> s.stats().totalGapMinutes())
            .thenComparingInt(s -> s.stats().daysUsed().size())
            .thenComparingInt(s -> s.stats().latestEnd() == null ? 0 : s.stats().latestEnd())
            .thenComparing(Scored::signature);

    public List<RankedSchedule> rank(List<List<Placement>> schedules, SchedulePreferences prefs, int limit) {
        List<Scored> scored = new ArrayList<>(schedules.size());
        for (List<Placement> schedule : schedules) {
            ScheduleStats stats = analyzer.analyze(schedule, prefs.workingDays());
            scored.add(new Scored(schedule, stats, scorer.score(schedule, stats, prefs), signature(schedule)));
        }
        scored.sort(ORDER);
        List<RankedSchedule> result = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, scored.size()); i++) {
            Scored s = scored.get(i);
            result.add(new RankedSchedule(i + 1, s.placements(), s.stats(), s.score(), s.signature()));
        }
        return result;
    }

    static String signature(List<Placement> schedule) {
        return schedule.stream()
                .map(p -> p.section().id())
                .sorted()
                .map(id -> String.format("%019d", id))
                .collect(Collectors.joining("-"));
    }
}
