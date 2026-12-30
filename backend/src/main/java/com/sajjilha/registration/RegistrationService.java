package com.sajjilha.registration;

import com.sajjilha.common.ApiException;
import com.sajjilha.common.Messages;
import com.sajjilha.course.Course;
import com.sajjilha.course.CourseMapper;
import com.sajjilha.course.Section;
import com.sajjilha.course.SectionStatus;
import com.sajjilha.engine.AlternativeFinder;
import com.sajjilha.engine.model.CourseRequest;
import com.sajjilha.engine.model.Placement;
import com.sajjilha.plan.Plan;
import com.sajjilha.plan.PlanMapper;
import com.sajjilha.plan.PlanService;
import com.sajjilha.schedule.SavedSchedule;
import com.sajjilha.schedule.SavedScheduleRepository;
import com.sajjilha.schedule.ScheduleService;
import com.sajjilha.schedule.ScheduleViews;
import com.sajjilha.security.AuthUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class RegistrationService {
    private final RegistrationSessionRepository sessions;
    private final SavedScheduleRepository savedSchedules;
    private final ScheduleService schedules;
    private final PlanService plans;
    private final AlternativeFinder finder;
    private final ScheduleViews views;
    private final Messages messages;

    public RegistrationService(RegistrationSessionRepository sessions, SavedScheduleRepository savedSchedules,
                               ScheduleService schedules, PlanService plans, AlternativeFinder finder,
                               ScheduleViews views, Messages messages) {
        this.sessions = sessions;
        this.savedSchedules = savedSchedules;
        this.schedules = schedules;
        this.plans = plans;
        this.finder = finder;
        this.views = views;
        this.messages = messages;
    }

    @Transactional
    public RegistrationDtos.SessionDto start(Long scheduleId, AuthUser me) {
        SavedSchedule schedule = schedules.requireOwned(scheduleId, me);
        Plan plan = schedule.getPlan();
        Optional<RegistrationSession> active = sessions.findByPlanIdAndStatus(plan.getId(), RegistrationSession.Status.ACTIVE);
        if (active.isPresent()) {
            RegistrationSession existing = active.get();
            if (existing.getSchedule() != null && existing.getSchedule().getId().equals(scheduleId)) {
                return toDto(existing);
            }
            throw ApiException.conflict("SESSION_ALREADY_ACTIVE", existing.getId());
        }
        if (schedule.getSections().isEmpty()) {
            throw ApiException.unprocessable("SCHEDULE_EMPTY");
        }
        List<Section> queue = new ArrayList<>(schedule.getSections());
        queue.sort(Comparator
                .comparingLong((Section s) -> s.getCourse().getSections().stream().filter(Section::isOpen).count())
                .thenComparing(s -> -s.getCourse().getCreditHours())
                .thenComparing(s -> s.getCourse().getCode()));

        RegistrationSession session = new RegistrationSession(plan, schedule);
        for (int i = 0; i < queue.size(); i++) {
            session.addItem(new RegistrationItem(session, i, queue.get(i)));
        }
        return toDto(sessions.save(session));
    }

    @Transactional(readOnly = true)
    public RegistrationDtos.SessionDto get(Long sessionId, AuthUser me) {
        return toDto(requireOwned(sessionId, me));
    }

    @Transactional(readOnly = true)
    public Optional<RegistrationDtos.SessionDto> active(Long planId, AuthUser me) {
        plans.requireOwned(planId, me);
        return sessions.findByPlanIdAndStatus(planId, RegistrationSession.Status.ACTIVE).map(this::toDto);
    }

    @Transactional
    public RegistrationDtos.SessionDto markRegistered(Long sessionId, Long itemId, AuthUser me) {
        RegistrationSession session = requireActive(sessionId, me);
        RegistrationItem item = requireOpenItem(session, itemId);
        Section planned = item.getPlannedSection();
        if (planned == null) {
            throw ApiException.conflict("PLANNED_SECTION_REMOVED", item.getCourseCode());
        }
        item.markRegistered(planned, null);
        return toDto(session);
    }

    @Transactional
    public RegistrationDtos.AlternativesDto markUnavailable(Long sessionId, Long itemId, AuthUser me) {
        RegistrationSession session = requireActive(sessionId, me);
        RegistrationItem item = requireOpenItem(session, itemId);
        if (item.getPlannedSection() != null) {
            item.getPlannedSection().setStatus(SectionStatus.CLOSED);
        }
        item.markNeedsAlternative();
        return alternativesFor(session, item);
    }

    @Transactional(readOnly = true)
    public RegistrationDtos.AlternativesDto alternatives(Long sessionId, Long itemId, AuthUser me) {
        RegistrationSession session = requireOwned(sessionId, me);
        return alternativesFor(session, requireItem(session, itemId));
    }

    @Transactional
    public RegistrationDtos.SessionDto acceptAlternative(Long sessionId, Long itemId, Long sectionId, AuthUser me) {
        RegistrationSession session = requireActive(sessionId, me);
        RegistrationItem item = requireOpenItem(session, itemId);
        AlternativeFinder.Result result = runFinder(session, item);
        AlternativeFinder.Candidate chosen = result.candidates().stream()
                .filter(c -> c.section().id() == sectionId)
                .findFirst()
                .orElseThrow(() -> ApiException.conflict("ALTERNATIVE_NOT_VALID"));
        Section section = item.getCourse().getSections().stream()
                .filter(s -> s.getId().equals(sectionId)).findFirst().orElseThrow();
        item.markRegistered(section, chosen.tier().name());

        Set<String> affected = Set.copyOf(chosen.affectedPlannedCourses());
        session.getItems().stream()
                .filter(i -> i.getStatus() == RegistrationItem.Status.PENDING && affected.contains(i.getCourseCode()))
                .forEach(RegistrationItem::markNeedsAlternative);
        return toDto(session);
    }

    @Transactional
    public RegistrationDtos.SessionDto skip(Long sessionId, Long itemId, AuthUser me) {
        RegistrationSession session = requireActive(sessionId, me);
        requireOpenItem(session, itemId).skip();
        return toDto(session);
    }

    @Transactional
    public RegistrationDtos.SessionDto retry(Long sessionId, Long itemId, AuthUser me) {
        RegistrationSession session = requireOwned(sessionId, me);
        RegistrationItem item = requireItem(session, itemId);
        if (item.getStatus() != RegistrationItem.Status.SKIPPED) {
            throw ApiException.conflict("ITEM_NOT_SKIPPED");
        }
        if (!session.isActive()) {
            sessions.findByPlanIdAndStatus(session.getPlan().getId(), RegistrationSession.Status.ACTIVE)
                    .ifPresent(other -> {
                        throw ApiException.conflict("SESSION_ALREADY_ACTIVE", other.getId());
                    });
            session.reopen();
        }
        item.retry();
        return toDto(session);
    }

    @Transactional
    public RegistrationDtos.SummaryDto complete(Long sessionId, AuthUser me) {
        RegistrationSession session = requireActive(sessionId, me);
        session.complete();
        Plan plan = session.getPlan();
        savedSchedules.deleteAll(savedSchedules.findByPlanIdAndKind(plan.getId(), SavedSchedule.Kind.FINAL));
        Set<Section> registered = registeredSections(session);
        if (!registered.isEmpty()) {
            savedSchedules.save(new SavedSchedule(plan, messages.get("schedule.finalLabel"), SavedSchedule.Kind.FINAL,
                    null, registered));
        }
        sessions.flush();
        return summaryOf(session);
    }

    @Transactional
    public void abandon(Long sessionId, AuthUser me) {
        sessions.delete(requireActive(sessionId, me));
    }

    @Transactional(readOnly = true)
    public RegistrationDtos.SummaryDto summary(Long sessionId, AuthUser me) {
        return summaryOf(requireOwned(sessionId, me));
    }

    private RegistrationDtos.SummaryDto summaryOf(RegistrationSession session) {
        Plan plan = session.getPlan();
        int p1 = 0;
        int p2 = 0;
        List<RegistrationDtos.CourseOutcomeDto> outcomes = new ArrayList<>();
        for (RegistrationItem i : session.getItems()) {
            if ("P1".equals(i.getAlternativeTier())) {
                p1++;
            } else if ("P2".equals(i.getAlternativeTier())) {
                p2++;
            }
            boolean changed = i.getStatus() == RegistrationItem.Status.REGISTERED
                    && i.getFinalSectionNumber() != null
                    && !i.getFinalSectionNumber().equals(i.getPlannedSectionNumber());
            outcomes.add(new RegistrationDtos.CourseOutcomeDto(i.getCourseCode(), i.getCourseName(), i.getCreditHours(),
                    i.getStatus().name(), i.getPlannedSectionNumber(), i.getFinalSectionNumber(), i.getFinalCrn(),
                    i.getAlternativeTier(), changed));
        }
        Long finalId = savedSchedules.findFirstByPlanIdAndKindOrderByCreatedAtDesc(plan.getId(), SavedSchedule.Kind.FINAL)
                .map(SavedSchedule::getId).orElse(null);
        return new RegistrationDtos.SummaryDto(session.getId(), session.getStatus().name(), progress(session),
                p1 + p2, p1, p2, views.stats(schedules.stats(registeredSections(session), plan)), outcomes, finalId);
    }

    private RegistrationDtos.AlternativesDto alternativesFor(RegistrationSession session, RegistrationItem item) {
        AlternativeFinder.Result r = runFinder(session, item);
        List<RegistrationDtos.CandidateDto> candidates = r.candidates().stream().map(c -> candidate(item, c))
                .sorted(java.util.Comparator.comparingInt(c -> c.backupRank() == null ? Integer.MAX_VALUE : c.backupRank()))
                .toList();
        String tier = r.tier().name();
        String summary = messages.reason(r.summary());
        if (!candidates.isEmpty() && candidates.get(0).backupRank() != null) {
            RegistrationDtos.CandidateDto first = candidates.get(0);
            tier = first.tier();
            summary = messages.reason(com.sajjilha.engine.model.Reason.of("ALT_BACKUP_FOUND", item.getCourseCode(),
                    first.section().sectionNumber(), first.backupRank()));
        }
        return new RegistrationDtos.AlternativesDto(item.getId(), item.getCourseCode(), tier,
                summary, r.recommended() == null ? null : candidates.get(0), candidates,
                r.rejected().stream().map(x -> new RegistrationDtos.RejectedDto(x.section().sectionNumber(),
                        x.section().crn(), messages.reason(x.reason()))).toList());
    }

    private RegistrationDtos.CandidateDto candidate(RegistrationItem item, AlternativeFinder.Candidate c) {
        Section section = item.getCourse().getSections().stream()
                .filter(s -> s.getId() == c.section().id()).findFirst().orElseThrow();
        return new RegistrationDtos.CandidateDto(views.section(section), c.tier().name(),
                c.reasons().stream().map(messages::reason).toList(), c.affectedPlannedCourses(), c.score(),
                section.isBackup() ? section.getPickRank() : null);
    }

    private AlternativeFinder.Result runFinder(RegistrationSession session, RegistrationItem item) {
        Course course = item.getCourse();
        if (course == null) {
            throw ApiException.conflict("COURSE_REMOVED", item.getCourseCode());
        }
        CourseRequest request = CourseMapper.toEngine(course);
        long unavailable = item.getPlannedSection() == null ? -1 : item.getPlannedSection().getId();
        List<Placement> registered = ScheduleService.placements(registeredSections(session));
        List<Section> stillPlanned = session.getItems().stream()
                .filter(i -> i != item && i.isOpenForAction() && i.getPlannedSection() != null)
                .map(RegistrationItem::getPlannedSection)
                .toList();
        return finder.find(request, unavailable, registered, ScheduleService.placements(stillPlanned),
                PlanMapper.toEngine(session.getPlan()));
    }

    private static Set<Section> registeredSections(RegistrationSession session) {
        Set<Section> set = new LinkedHashSet<>();
        for (RegistrationItem i : session.getItems()) {
            if (i.getStatus() == RegistrationItem.Status.REGISTERED && i.getFinalSection() != null) {
                set.add(i.getFinalSection());
            }
        }
        return set;
    }

    private RegistrationDtos.SessionDto toDto(RegistrationSession s) {
        List<RegistrationDtos.ItemDto> items = s.getItems().stream().map(i -> {
            Section shown = i.getFinalSection() != null ? i.getFinalSection() : i.getPlannedSection();
            return new RegistrationDtos.ItemDto(i.getId(), i.getPosition(), i.getStatus().name(),
                    i.getCourse() == null ? null : i.getCourse().getId(), i.getCourseCode(), i.getCourseName(),
                    i.getCreditHours(), i.getPlannedSection() == null ? null : i.getPlannedSection().getId(),
                    i.getPlannedSectionNumber(), i.getPlannedCrn(),
                    i.getFinalSection() == null ? null : i.getFinalSection().getId(), i.getFinalSectionNumber(),
                    i.getFinalCrn(), i.getAlternativeTier(),
                    shown == null ? List.of() : CourseMapper.toMeetings(shown));
        }).toList();
        Long current = s.isActive() ? s.currentItem().map(RegistrationItem::getId).orElse(null) : null;
        return new RegistrationDtos.SessionDto(s.getId(), s.getPlan().getId(),
                s.getSchedule() == null ? null : s.getSchedule().getId(), s.getStatus().name(), s.getStartedAt(),
                s.getCompletedAt(), current, progress(s), items);
    }

    private static RegistrationDtos.ProgressDto progress(RegistrationSession s) {
        int registered = 0;
        int skipped = 0;
        int credits = 0;
        int planned = 0;
        for (RegistrationItem i : s.getItems()) {
            planned += i.getCreditHours();
            if (i.getStatus() == RegistrationItem.Status.REGISTERED) {
                registered++;
                credits += i.getCreditHours();
            } else if (i.getStatus() == RegistrationItem.Status.SKIPPED) {
                skipped++;
            }
        }
        int total = s.getItems().size();
        return new RegistrationDtos.ProgressDto(total, registered, skipped, total - registered - skipped, credits, planned);
    }

    private RegistrationSession requireOwned(Long sessionId, AuthUser me) {
        return sessions.findOwned(sessionId, me.id()).orElseThrow(() -> ApiException.notFound("session"));
    }

    private RegistrationSession requireActive(Long sessionId, AuthUser me) {
        RegistrationSession s = requireOwned(sessionId, me);
        if (!s.isActive()) {
            throw ApiException.conflict("SESSION_NOT_ACTIVE");
        }
        return s;
    }

    private static RegistrationItem requireItem(RegistrationSession session, Long itemId) {
        return session.getItems().stream().filter(i -> i.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> ApiException.notFound("item"));
    }

    private static RegistrationItem requireOpenItem(RegistrationSession session, Long itemId) {
        RegistrationItem item = requireItem(session, itemId);
        if (!item.isOpenForAction()) {
            throw ApiException.conflict("ITEM_ALREADY_DONE", item.getCourseCode());
        }
        return item;
    }
}
