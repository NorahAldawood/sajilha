package com.sajjilha.engine;

import com.sajjilha.engine.model.Placement;
import com.sajjilha.engine.model.Reason;
import com.sajjilha.engine.model.SchedulePreferences;
import com.sajjilha.engine.model.TimeSlot;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;

public final class PreferenceScorer {
    public static final int W_TIME_WINDOW = 30;
    public static final int W_DAYS_OFF = 25;
    public static final int W_GAPS = 25;
    public static final int W_COMPACTNESS = 20;

    static final int GAP_EXCESS_ZERO_AT = 300;
    static final int GAP_TOTAL_ZERO_AT = 600;

    public ScoreBreakdown score(List<Placement> schedule, ScheduleStats stats, SchedulePreferences prefs) {
        var time = timeWindow(schedule, stats, prefs);
        var days = daysOff(stats, prefs);
        var gaps = gaps(stats, prefs);
        var compact = compactness(stats, prefs);
        double sum = time.points() + days.points() + gaps.points() + compact.points();
        return new ScoreBreakdown((int) Math.round(sum), List.of(time, days, gaps, compact));
    }

    private ScoreBreakdown.Component timeWindow(List<Placement> schedule, ScheduleStats stats, SchedulePreferences prefs) {
        if (!prefs.hasTimeWindow()) {
            return component("TIME_WINDOW", W_TIME_WINDOW, W_TIME_WINDOW, Reason.of("SCORE_NO_TIME_PREFERENCE"));
        }
        if (stats.classMinutes() == 0) {
            return component("TIME_WINDOW", W_TIME_WINDOW, W_TIME_WINDOW, Reason.of("SCORE_TIME_WINDOW", 0));
        }
        int inside = 0;
        for (Placement p : schedule) {
            for (TimeSlot s : p.section().slots()) {
                inside += Math.max(0, Math.min(s.endMinute(), prefs.windowEnd()) - Math.max(s.startMinute(), prefs.windowStart()));
            }
        }
        int outside = stats.classMinutes() - inside;
        double points = W_TIME_WINDOW * (double) inside / stats.classMinutes();
        return component("TIME_WINDOW", points, W_TIME_WINDOW, Reason.of("SCORE_TIME_WINDOW", outside));
    }

    private ScoreBreakdown.Component daysOff(ScheduleStats stats, SchedulePreferences prefs) {
        Set<DayOfWeek> wanted = prefs.daysOffWithinWeek();
        if (wanted.isEmpty()) {
            return component("DAYS_OFF", W_DAYS_OFF, W_DAYS_OFF, Reason.of("SCORE_NO_DAYS_OFF_PREFERENCE"));
        }
        long kept = wanted.stream().filter(d -> !stats.daysUsed().contains(d)).count();
        double points = W_DAYS_OFF * (double) kept / wanted.size();
        return component("DAYS_OFF", points, W_DAYS_OFF, Reason.of("SCORE_DAYS_OFF", kept, wanted.size()));
    }

    private ScoreBreakdown.Component gaps(ScheduleStats stats, SchedulePreferences prefs) {
        if (prefs.maxGapMinutes() != null) {
            int excess = 0;
            for (ScheduleStats.DayStats day : stats.perDay().values()) {
                for (int gap : day.gaps()) {
                    excess += Math.max(0, gap - prefs.maxGapMinutes());
                }
            }
            double points = W_GAPS * Math.max(0.0, 1.0 - (double) excess / GAP_EXCESS_ZERO_AT);
            return component("GAPS", points, W_GAPS, Reason.of("SCORE_GAPS_TOLERANCE", excess, prefs.maxGapMinutes()));
        }
        int total = stats.totalGapMinutes();
        double points = W_GAPS * (1.0 - Math.min(total, GAP_TOTAL_ZERO_AT) / (double) GAP_TOTAL_ZERO_AT);
        return component("GAPS", points, W_GAPS, Reason.of("SCORE_GAPS_TOTAL", total));
    }

    private ScoreBreakdown.Component compactness(ScheduleStats stats, SchedulePreferences prefs) {
        int week = prefs.workingDays().size();
        int used = stats.daysUsed().size();
        double points;
        if (used <= 1 || week <= 1) {
            points = W_COMPACTNESS;
        } else {
            points = W_COMPACTNESS * Math.max(0.0, (double) (week - used) / (week - 1));
        }
        return component("COMPACTNESS", points, W_COMPACTNESS, Reason.of("SCORE_DAYS_USED", used, week));
    }

    private static ScoreBreakdown.Component component(String factor, double points, int max, Reason reason) {
        return new ScoreBreakdown.Component(factor, Math.round(points * 10) / 10.0, max, reason);
    }
}
