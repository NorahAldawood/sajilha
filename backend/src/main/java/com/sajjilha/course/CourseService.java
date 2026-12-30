package com.sajjilha.course;

import com.sajjilha.common.ApiException;
import com.sajjilha.engine.model.TimeSlot;
import com.sajjilha.plan.Plan;
import com.sajjilha.plan.PlanService;
import com.sajjilha.schedule.SavedScheduleRepository;
import com.sajjilha.security.AuthUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class CourseService {
    private final CourseRepository courses;
    private final SectionRepository sections;
    private final SavedScheduleRepository savedSchedules;
    private final PlanService plans;

    public CourseService(CourseRepository courses, SectionRepository sections,
                         SavedScheduleRepository savedSchedules, PlanService plans) {
        this.courses = courses;
        this.sections = sections;
        this.savedSchedules = savedSchedules;
        this.plans = plans;
    }

    @Transactional(readOnly = true)
    public List<CourseDtos.CourseResponse> list(Long planId, AuthUser me) {
        plans.requireOwned(planId, me);
        return courses.findByPlanIdOrderByCodeAsc(planId).stream().map(CourseMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CourseDtos.CourseResponse get(Long courseId, AuthUser me) {
        return CourseMapper.toResponse(requireOwned(courseId, me));
    }

    @Transactional
    public CourseDtos.CourseResponse create(Long planId, CourseDtos.CourseRequest req, AuthUser me) {
        Plan plan = plans.requireOwned(planId, me);
        String code = normalizeCode(req.code());
        validateSections(req);
        if (courses.existsByPlanIdAndCodeIgnoreCase(planId, code)) {
            throw ApiException.conflict("COURSE_CODE_TAKEN", code);
        }
        Course course = new Course(plan, code, req.name().trim(), req.creditHours());
        for (CourseDtos.SectionRequest s : req.sections()) {
            Section section = course.addSection(s.sectionNumber().trim(), blankToNull(s.crn()),
                    blankToNull(s.instructor()), s.status());
            section.replaceMeetings(toSpecs(s));
        }
        Course saved = courses.save(course);
        savedSchedules.deleteStalePlanned(planId);
        return CourseMapper.toResponse(saved);
    }

    @Transactional
    public CourseDtos.CourseResponse update(Long courseId, CourseDtos.CourseRequest req, AuthUser me) {
        Course course = requireOwned(courseId, me);
        Long planId = course.getPlan().getId();
        String code = normalizeCode(req.code());
        validateSections(req);
        if (courses.existsByPlanIdAndCodeIgnoreCaseAndIdNot(planId, code, courseId)) {
            throw ApiException.conflict("COURSE_CODE_TAKEN", code);
        }
        course.update(code, req.name().trim(), req.creditHours());

        Map<Long, Section> existing = new HashMap<>();
        course.getSections().forEach(s -> existing.put(s.getId(), s));
        Set<Long> kept = new HashSet<>();
        for (CourseDtos.SectionRequest s : req.sections()) {
            if (s.id() != null) {
                if (!existing.containsKey(s.id())) {
                    throw ApiException.badRequest("SECTION_NOT_IN_COURSE", s.id());
                }
                kept.add(s.id());
            }
        }
        new ArrayList<>(course.getSections()).stream()
                .filter(s -> !kept.contains(s.getId()))
                .forEach(course::removeSection);
        courses.flush();
        List<CourseDtos.SectionRequest> additions = new ArrayList<>();
        for (CourseDtos.SectionRequest s : req.sections()) {
            if (s.id() != null) {
                Section section = existing.get(s.id());
                section.update(s.sectionNumber().trim(), blankToNull(s.crn()), blankToNull(s.instructor()), s.status());
                section.replaceMeetings(toSpecs(s));
            } else {
                additions.add(s);
            }
        }
        courses.flush();
        for (CourseDtos.SectionRequest s : additions) {
            course.addSection(s.sectionNumber().trim(), blankToNull(s.crn()), blankToNull(s.instructor()), s.status())
                    .replaceMeetings(toSpecs(s));
        }
        courses.flush();
        savedSchedules.deleteStalePlanned(planId);
        return CourseMapper.toResponse(courses.findById(courseId).orElseThrow());
    }

    @Transactional
    public void delete(Long courseId, AuthUser me) {
        Course course = requireOwned(courseId, me);
        Long planId = course.getPlan().getId();
        courses.delete(course);
        courses.flush();
        savedSchedules.deleteStalePlanned(planId);
    }

    @Transactional
    public CourseDtos.SectionResponse setSectionStatus(Long sectionId, SectionStatus status, AuthUser me) {
        Section section = sections.findOwned(sectionId, me.id()).orElseThrow(() -> ApiException.notFound("section"));
        section.setStatus(status);
        return CourseMapper.toResponse(section);
    }

    @Transactional
    public CourseDtos.CourseResponse setIncluded(Long courseId, boolean included, AuthUser me) {
        Course course = requireOwned(courseId, me);
        course.setIncluded(included);
        return CourseMapper.toResponse(course);
    }

    @Transactional
    public CourseDtos.CourseResponse setPicks(Long courseId, CourseDtos.PicksRequest req, AuthUser me) {
        Course course = requireOwned(courseId, me);
        Map<Long, Section> byId = new HashMap<>();
        course.getSections().forEach(s -> byId.put(s.getId(), s));
        List<Long> backups = req.backupSectionIds();
        if (new HashSet<>(backups).size() != backups.size()
                || (req.pickedSectionId() != null && backups.contains(req.pickedSectionId()))) {
            throw ApiException.unprocessable("PICK_REPEATED");
        }
        if ((req.pickedSectionId() != null && !byId.containsKey(req.pickedSectionId()))
                || !byId.keySet().containsAll(backups)) {
            throw ApiException.notFound("section");
        }
        course.getSections().forEach(s -> s.setPickRank(null));
        if (req.pickedSectionId() != null) {
            byId.get(req.pickedSectionId()).setPickRank(0);
        }
        for (int i = 0; i < backups.size(); i++) {
            byId.get(backups.get(i)).setPickRank(i + 1);
        }
        return CourseMapper.toResponse(course);
    }

    private Course requireOwned(Long courseId, AuthUser me) {
        return courses.findOwned(courseId, me.id()).orElseThrow(() -> ApiException.notFound("course"));
    }

    static void validateSections(CourseDtos.CourseRequest req) {
        Set<String> numbers = new HashSet<>();
        for (CourseDtos.SectionRequest s : req.sections()) {
            String number = s.sectionNumber().trim().toLowerCase(Locale.ROOT);
            if (!numbers.add(number)) {
                throw ApiException.unprocessable("DUPLICATE_SECTION_NUMBER", s.sectionNumber().trim());
            }
            List<CourseDtos.MeetingRequest> m = s.meetings();
            for (int i = 0; i < m.size(); i++) {
                for (int j = i + 1; j < m.size(); j++) {
                    TimeSlot a = new TimeSlot(m.get(i).day(), m.get(i).startMinute(), m.get(i).endMinute());
                    TimeSlot b = new TimeSlot(m.get(j).day(), m.get(j).startMinute(), m.get(j).endMinute());
                    if (a.overlaps(b)) {
                        throw ApiException.unprocessable("SECTION_SELF_OVERLAP", s.sectionNumber().trim());
                    }
                }
            }
        }
    }

    private static List<MeetingTime.Spec> toSpecs(CourseDtos.SectionRequest s) {
        return s.meetings().stream()
                .map(m -> new MeetingTime.Spec(m.day(), m.startMinute(), m.endMinute(), blankToNull(m.location())))
                .toList();
    }

    static String normalizeCode(String code) {
        return code.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
