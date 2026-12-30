package com.sajjilha.schedule;

import com.sajjilha.common.Messages;
import com.sajjilha.course.Course;
import com.sajjilha.course.CourseMapper;
import com.sajjilha.course.Section;
import com.sajjilha.engine.GenerationResult;
import com.sajjilha.engine.ScheduleStats;
import com.sajjilha.engine.ScoreBreakdown;
import com.sajjilha.engine.model.Reason;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class ScheduleViews {
    private final Messages messages;

    public ScheduleViews(Messages messages) {
        this.messages = messages;
    }

    public ScheduleDtos.ReasonDto reason(Reason r) {
        return new ScheduleDtos.ReasonDto(r.code(), messages.reason(r));
    }

    public ScheduleDtos.DiagnosticsDto diagnostics(GenerationResult r) {
        return new ScheduleDtos.DiagnosticsDto(r.truncated(), r.reasons().stream().map(this::reason).toList());
    }

    public ScheduleDtos.StatsDto stats(ScheduleStats s) {
        return new ScheduleDtos.StatsDto(s.creditHours(), s.courseCount(), s.daysUsed(), s.earliestStart(),
                s.latestEnd(), s.classMinutes(), s.totalGapMinutes(), s.longestGapMinutes());
    }

    public ScheduleDtos.ScoreDto score(ScoreBreakdown b) {
        return new ScheduleDtos.ScoreDto(b.total(), b.components().stream()
                .map(c -> new ScheduleDtos.ScoreComponentDto(c.factor(), c.points(), c.maxPoints(),
                        messages.reason(c.explanation())))
                .toList());
    }

    public ScheduleDtos.ScheduleSectionDto section(Section s) {
        Course c = s.getCourse();
        return new ScheduleDtos.ScheduleSectionDto(s.getId(), c.getId(), c.getCode(), c.getName(), c.getCreditHours(),
                s.getSectionNumber(), s.getCrn(), s.getInstructor(), s.getStatus(), CourseMapper.toMeetings(s));
    }

    public ScheduleDtos.ScheduleSectionDto section(long id, Map<Long, Section> byId) {
        return section(byId.get(id));
    }
}
