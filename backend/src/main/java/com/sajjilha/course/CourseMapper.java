package com.sajjilha.course;

import com.sajjilha.engine.model.CourseRequest;
import com.sajjilha.engine.model.SectionOption;
import com.sajjilha.engine.model.TimeSlot;

import java.util.List;

public final class CourseMapper {
    private CourseMapper() {
    }

    public static CourseDtos.CourseResponse toResponse(Course c) {
        return new CourseDtos.CourseResponse(c.getId(), c.getPlan().getId(), c.getCode(), c.getName(),
                c.getCreditHours(), c.isIncluded(), c.getSections().stream().map(CourseMapper::toResponse).toList());
    }

    public static CourseDtos.SectionResponse toResponse(Section s) {
        return new CourseDtos.SectionResponse(s.getId(), s.getSectionNumber(), s.getCrn(), s.getInstructor(),
                s.getStatus(), toMeetings(s), s.getPickRank());
    }

    public static List<CourseDtos.MeetingResponse> toMeetings(Section s) {
        return s.getMeetings().stream()
                .map(m -> new CourseDtos.MeetingResponse(m.getDay(), m.getStartMinute(), m.getEndMinute(), m.getLocation()))
                .toList();
    }

    public static CourseRequest toEngine(Course c) {
        return new CourseRequest(c.getId(), c.getCode(), c.getCreditHours(),
                c.getSections().stream().map(CourseMapper::toEngine).toList());
    }

    public static SectionOption toEngine(Section s) {
        List<TimeSlot> slots = s.getMeetings().stream()
                .map(m -> new TimeSlot(m.getDay(), m.getStartMinute(), m.getEndMinute()))
                .toList();
        return new SectionOption(s.getId(), s.getCourse().getId(), s.getSectionNumber(), s.getCrn(), s.isOpen(), slots);
    }
}
