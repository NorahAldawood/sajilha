package com.sajjilha.schedule;

import com.sajjilha.common.ApiException;
import com.sajjilha.config.AppProperties;
import com.sajjilha.course.Course;
import com.sajjilha.course.CourseMapper;
import com.sajjilha.course.CourseRepository;
import com.sajjilha.course.Section;
import com.sajjilha.course.SectionRepository;
import com.sajjilha.engine.GenerationLimits;
import com.sajjilha.engine.GenerationResult;
import com.sajjilha.engine.PreferenceScorer;
import com.sajjilha.engine.ScheduleAnalyzer;
import com.sajjilha.engine.ScheduleGenerator;
import com.sajjilha.engine.ScheduleRanker;
import com.sajjilha.engine.ScheduleStats;
import com.sajjilha.engine.ScoreBreakdown;
import com.sajjilha.engine.model.CourseRequest;
import com.sajjilha.engine.model.Placement;
import com.sajjilha.engine.model.SchedulePreferences;
import com.sajjilha.plan.Plan;
import com.sajjilha.plan.PlanDtos;
import com.sajjilha.plan.PlanMapper;
import com.sajjilha.plan.PlanService;
import com.sajjilha.security.AuthUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ScheduleService {
    private final PlanService plans;
    private final CourseRepository courses;
    private final SectionRepository sections;
    private final SavedScheduleRepository saved;
    private final ScheduleGenerator generator;
    private final ScheduleRanker ranker;
    private final ScheduleAnalyzer analyzer;
    private final PreferenceScorer scorer;
    private final GenerationLimits limits;
    private final ScheduleViews views;
    private final AppProperties props;

    public ScheduleService(PlanService plans, CourseRepository courses, SectionRepository sections,
                           SavedScheduleRepository saved, ScheduleGenerator generator, ScheduleRanker ranker,
                           ScheduleAnalyzer analyzer, PreferenceScorer scorer, GenerationLimits limits,
                           ScheduleViews views, AppProperties props) {
        this.plans = plans;
        this.courses = courses;
        this.sections = sections;
        this.saved = saved;
        this.generator = generator;
        this.ranker = ranker;
        this.analyzer = analyzer;
        this.scorer = scorer;
        this.limits = limits;
        this.views = views;
        this.props = props;
    }

    @Transactional(readOnly = true)
    public ScheduleDtos.GenerateResponse generate(Long planId, ScheduleDtos.GenerateRequest req, AuthUser me) {
        Plan plan = plans.requireOwned(planId, me);
        SchedulePreferences prefs = preferences(plan, req == null ? null : req.preferences());
        List<Course> selected = loadCourses(planId, req == null ? null : req.courseIds());
        GenerationResult result = generator.generate(toEngine(selected), prefs, limits);

        int limit = req != null && req.limit() != null ? req.limit() : props.engine().maxReturned();
        List<ScheduleRanker.RankedSchedule> ranked = ranker.rank(result.schedules(), prefs, limit);

        Map<Long, Section> byId = sectionIndex(selected);
        List<ScheduleDtos.GeneratedScheduleDto> dtos = ranked.stream()
                .map(r -> new ScheduleDtos.GeneratedScheduleDto(r.rank(), r.signature(), views.score(r.score()),
                        views.stats(r.stats()),
                        r.placements().stream().map(p -> views.section(p.section().id(), byId)).toList()))
                .toList();
        return new ScheduleDtos.GenerateResponse(result.schedules().size(), dtos.size(),
                explainEmptySelection(planId, selected, views.diagnostics(result)), dtos);
    }

    @Transactional(readOnly = true)
    public ScheduleDtos.PreviewResponse preview(Long planId, PlanDtos.PreferencesRequest prefsReq, AuthUser me) {
        Plan plan = plans.requireOwned(planId, me);
        SchedulePreferences prefs = preferences(plan, prefsReq);
        List<Course> selected = loadCourses(planId, null);
        GenerationResult result = generator.generate(toEngine(selected), prefs, limits);
        return new ScheduleDtos.PreviewResponse(result.schedules().size(), result.truncated(),
                explainEmptySelection(planId, selected, views.diagnostics(result)).reasons());
    }

    @Transactional
    public ScheduleDtos.SavedScheduleDto save(Long planId, ScheduleDtos.SaveScheduleRequest req, AuthUser me) {
        Plan plan = plans.requireOwned(planId, me);
        Set<Section> chosen = validatedSections(planId, req.sectionIds());
        Integer score = scorer.score(placements(chosen), stats(chosen, plan), PlanMapper.toEngine(plan)).total();
        SavedSchedule schedule = saved.save(new SavedSchedule(plan, req.label().trim(), SavedSchedule.Kind.PLANNED,
                score, chosen));
        if (req.select()) {
            select(schedule);
        }
        return toDto(schedule, plan);
    }

    @Transactional(readOnly = true)
    public List<ScheduleDtos.SavedScheduleDto> list(Long planId, AuthUser me) {
        Plan plan = plans.requireOwned(planId, me);
        return saved.findByPlanIdOrderByCreatedAtDesc(planId).stream().map(s -> toDto(s, plan)).toList();
    }

    @Transactional(readOnly = true)
    public ScheduleDtos.SavedScheduleDto get(Long scheduleId, AuthUser me) {
        SavedSchedule s = requireOwned(scheduleId, me);
        return toDto(s, s.getPlan());
    }

    @Transactional
    public ScheduleDtos.SavedScheduleDto selectSchedule(Long scheduleId, AuthUser me) {
        SavedSchedule s = requireOwned(scheduleId, me);
        Long id = s.getId();
        select(s);
        SavedSchedule reloaded = saved.findById(id).orElseThrow();
        return toDto(reloaded, reloaded.getPlan());
    }

    @Transactional
    public void delete(Long scheduleId, AuthUser me) {
        saved.delete(requireOwned(scheduleId, me));
    }

    public SavedSchedule requireOwned(Long scheduleId, AuthUser me) {
        return saved.findOwned(scheduleId, me.id()).orElseThrow(() -> ApiException.notFound("schedule"));
    }

    private void select(SavedSchedule schedule) {
        Long id = schedule.getId();
        saved.clearSelection(schedule.getPlan().getId()); // clears the persistence context too
        saved.findById(id).orElseThrow().setSelected(true);
    }

    Set<Section> validatedSections(Long planId, List<Long> ids) {
        Set<Long> unique = new LinkedHashSet<>(ids);
        List<Section> found = new ArrayList<>(sections.findInPlan(unique, planId));
        if (found.size() != unique.size()) {
            throw ApiException.badRequest("SECTION_NOT_IN_PLAN");
        }
        Set<Long> courseIds = new HashSet<>();
        for (Section s : found) {
            if (!courseIds.add(s.getCourse().getId())) {
                throw ApiException.unprocessable("TWO_SECTIONS_SAME_COURSE", s.getCourse().getCode());
            }
        }
        for (int i = 0; i < found.size(); i++) {
            for (int j = i + 1; j < found.size(); j++) {
                if (CourseMapper.toEngine(found.get(i)).conflictsWith(CourseMapper.toEngine(found.get(j)))) {
                    throw ApiException.unprocessable("SCHEDULE_HAS_CONFLICT",
                            found.get(i).getCourse().getCode(), found.get(j).getCourse().getCode());
                }
            }
        }
        found.sort(Comparator.comparing(s -> s.getCourse().getCode()));
        return new LinkedHashSet<>(found);
    }

    public ScheduleDtos.SavedScheduleDto toDto(SavedSchedule s, Plan plan) {
        List<Section> ordered = new ArrayList<>(s.getSections());
        ordered.sort(Comparator.comparing(sec -> sec.getCourse().getCode()));
        List<Placement> placements = placements(ordered);
        ScheduleStats stats = analyzer.analyze(placements, plan.getWorkingDays());
        ScoreBreakdown score = scorer.score(placements, stats, PlanMapper.toEngine(plan));
        return new ScheduleDtos.SavedScheduleDto(s.getId(), plan.getId(), s.getLabel(), s.getKind().name(),
                s.isSelected(), s.getCreatedAt(), views.score(score), views.stats(stats),
                ordered.stream().map(views::section).toList());
    }

    public ScheduleStats stats(Iterable<Section> secs, Plan plan) {
        return analyzer.analyze(placements(secs), plan.getWorkingDays());
    }

    public static List<Placement> placements(Iterable<Section> secs) {
        List<Placement> list = new ArrayList<>();
        for (Section s : secs) {
            CourseRequest course = new CourseRequest(s.getCourse().getId(), s.getCourse().getCode(),
                    s.getCourse().getCreditHours(), List.of());
            list.add(new Placement(course, CourseMapper.toEngine(s)));
        }
        return list;
    }

    private ScheduleDtos.DiagnosticsDto explainEmptySelection(Long planId, List<Course> selected, ScheduleDtos.DiagnosticsDto d) {
        if (!selected.isEmpty() || courses.countByPlanId(planId) == 0) {
            return d;
        }
        return new ScheduleDtos.DiagnosticsDto(d.truncated(), List.of(views.reason(com.sajjilha.engine.model.Reason.of("NO_COURSES_INCLUDED"))));
    }

    private List<Course> loadCourses(Long planId, List<Long> courseIds) {
        List<Course> list = courseIds == null || courseIds.isEmpty()
                ? new ArrayList<>(courses.findByPlanIdOrderByCodeAsc(planId).stream().filter(Course::isIncluded).toList())
                : courses.findByPlanIdAndIdIn(planId, courseIds);
        if (courseIds != null && !courseIds.isEmpty() && list.size() != new HashSet<>(courseIds).size()) {
            throw ApiException.badRequest("COURSE_NOT_IN_PLAN");
        }
        list.sort(Comparator.comparing(Course::getCode));
        for (Course c : list) {
            if (c.getSections().size() > props.engine().maxSectionsPerCourse()) {
                throw ApiException.unprocessable("TOO_MANY_SECTIONS", c.getCode(), props.engine().maxSectionsPerCourse());
            }
        }
        return list;
    }

    private static List<CourseRequest> toEngine(List<Course> list) {
        return list.stream().map(CourseMapper::toEngine).toList();
    }

    private static SchedulePreferences preferences(Plan plan, PlanDtos.PreferencesRequest override) {
        return override == null ? PlanMapper.toEngine(plan) : PlanMapper.toEngine(plan, override);
    }

    private static Map<Long, Section> sectionIndex(List<Course> list) {
        Map<Long, Section> byId = new HashMap<>();
        list.forEach(c -> c.getSections().forEach(s -> byId.put(s.getId(), s)));
        return byId;
    }
}
