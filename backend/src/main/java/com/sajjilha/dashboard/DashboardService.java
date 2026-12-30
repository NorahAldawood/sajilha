package com.sajjilha.dashboard;

import com.sajjilha.course.Course;
import com.sajjilha.course.CourseRepository;
import com.sajjilha.course.Section;
import com.sajjilha.plan.Plan;
import com.sajjilha.plan.PlanService;
import com.sajjilha.registration.RegistrationDtos;
import com.sajjilha.registration.RegistrationService;
import com.sajjilha.registration.RegistrationSession;
import com.sajjilha.registration.RegistrationSessionRepository;
import com.sajjilha.schedule.SavedScheduleRepository;
import com.sajjilha.schedule.ScheduleDtos;
import com.sajjilha.schedule.ScheduleService;
import com.sajjilha.security.AuthUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DashboardService {
    public record CourseLoad(String code, String name, int creditHours, int sections, int openSections) {
    }

    public record PlanDashboard(Long planId, String planName, int courseCount, int sectionCount, int openSections,
                                int closedSections, int totalCreditHours, long savedSchedules,
                                ScheduleDtos.SavedScheduleDto selectedSchedule,
                                RegistrationDtos.SessionDto activeSession,
                                RegistrationDtos.SummaryDto lastCompletedSession,
                                List<CourseLoad> courses) {
    }

    private final PlanService plans;
    private final CourseRepository courses;
    private final SavedScheduleRepository saved;
    private final ScheduleService schedules;
    private final RegistrationSessionRepository sessions;
    private final RegistrationService registration;

    public DashboardService(PlanService plans, CourseRepository courses, SavedScheduleRepository saved,
                            ScheduleService schedules, RegistrationSessionRepository sessions,
                            RegistrationService registration) {
        this.plans = plans;
        this.courses = courses;
        this.saved = saved;
        this.schedules = schedules;
        this.sessions = sessions;
        this.registration = registration;
    }

    @Transactional(readOnly = true)
    public PlanDashboard forPlan(Long planId, AuthUser me) {
        Plan plan = plans.requireOwned(planId, me);
        List<Course> list = courses.findByPlanIdOrderByCodeAsc(planId);
        int sections = 0;
        int open = 0;
        int credits = 0;
        for (Course c : list) {
            credits += c.getCreditHours();
            sections += c.getSections().size();
            open += (int) c.getSections().stream().filter(Section::isOpen).count();
        }
        List<CourseLoad> loads = list.stream().map(c -> new CourseLoad(c.getCode(), c.getName(), c.getCreditHours(),
                c.getSections().size(), (int) c.getSections().stream().filter(Section::isOpen).count())).toList();

        ScheduleDtos.SavedScheduleDto selected = saved.findByPlanIdAndSelectedTrue(planId)
                .map(s -> schedules.toDto(s, plan)).orElse(null);
        RegistrationDtos.SessionDto active = registration.active(planId, me).orElse(null);
        RegistrationDtos.SummaryDto last = sessions.findByPlanIdOrderByStartedAtDesc(planId).stream()
                .filter(s -> s.getStatus() == RegistrationSession.Status.COMPLETED)
                .findFirst()
                .map(s -> registration.summary(s.getId(), me))
                .orElse(null);
        return new PlanDashboard(plan.getId(), plan.getName(), list.size(), sections, open, sections - open,
                credits, saved.countByPlanId(planId), selected, active, last, loads);
    }
}
