package com.sajjilha.demo;

import com.sajjilha.course.Course;
import com.sajjilha.course.CourseRepository;
import com.sajjilha.course.MeetingTime;
import com.sajjilha.course.Section;
import com.sajjilha.course.SectionStatus;
import com.sajjilha.plan.Plan;
import com.sajjilha.plan.PlanRepository;
import com.sajjilha.schedule.ScheduleDtos;
import com.sajjilha.schedule.ScheduleService;
import com.sajjilha.security.AuthUser;
import com.sajjilha.user.UserRepository;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;

import static java.time.DayOfWeek.MONDAY;
import static java.time.DayOfWeek.SUNDAY;
import static java.time.DayOfWeek.THURSDAY;
import static java.time.DayOfWeek.TUESDAY;
import static java.time.DayOfWeek.WEDNESDAY;

@Service
public class DemoService {
    private record SampleMeeting(DayOfWeek day, String start, String end) {
    }

    private record SampleSection(String number, String crn, String instructor, boolean open, List<SampleMeeting> meetings) {
    }

    private record SampleCourse(String code, String nameAr, String nameEn, int credits, List<SampleSection> sections) {
    }

    // Sunday/Tuesday and Monday/Wednesday slots, like a real timetable
    private static List<SampleMeeting> sunTue(String from, String to) {
        return List.of(new SampleMeeting(SUNDAY, from, to), new SampleMeeting(TUESDAY, from, to));
    }

    private static List<SampleMeeting> monWed(String from, String to) {
        return List.of(new SampleMeeting(MONDAY, from, to), new SampleMeeting(WEDNESDAY, from, to));
    }

    private static List<SampleMeeting> thursday(String from, String to) {
        return List.of(new SampleMeeting(THURSDAY, from, to));
    }

    private static final List<SampleCourse> SAMPLE = List.of(
            new SampleCourse("CS 210", "هياكل البيانات", "Data Structures", 3, List.of(
                    new SampleSection("1", "30101", "Dr. Sara", true, sunTue("08:00", "09:15")),
                    new SampleSection("2", "30102", "Dr. Huda", true, monWed("10:00", "11:15")),
                    new SampleSection("3", "30103", "Dr. Sara", false, sunTue("11:00", "12:15")),
                    new SampleSection("4", "30104", "Dr. Reem", true, sunTue("13:00", "14:15")),
                    new SampleSection("5", "30105", "Dr. Huda", true, monWed("14:30", "15:45")))),
            new SampleCourse("CS 230", "نظم قواعد البيانات", "Database Systems", 3, List.of(
                    new SampleSection("1", "30201", "Dr. Amal", true, monWed("08:00", "09:15")),
                    new SampleSection("2", "30202", "Dr. Amal", true, sunTue("09:30", "10:45")),
                    new SampleSection("3", "30203", "Dr. Reem", true, monWed("13:00", "14:15")),
                    new SampleSection("4", "30204", "Dr. Ohood", false, sunTue("14:30", "15:45")),
                    new SampleSection("5", "30205", "Dr. Ohood", true, monWed("11:30", "12:45")))),
            new SampleCourse("CS 240", "تنظيم الحاسب", "Computer Organization", 3, List.of(
                    new SampleSection("1", "30701", "Dr. Ghada", true, sunTue("09:30", "10:45")),
                    new SampleSection("2", "30702", "Dr. Ghada", true, monWed("09:30", "10:45")),
                    new SampleSection("3", "30703", "Dr. Afnan", true, sunTue("13:00", "14:15")),
                    new SampleSection("4", "30704", "Dr. Afnan", false, monWed("13:00", "14:15")))),
            new SampleCourse("MATH 201", "الجبر الخطي", "Linear Algebra", 3, List.of(
                    new SampleSection("1", "30301", "Dr. Noura", true, sunTue("11:00", "12:15")),
                    new SampleSection("2", "30302", "Dr. Noura", false, monWed("11:30", "12:45")),
                    new SampleSection("3", "30303", "Dr. Jawaher", true, monWed("08:00", "09:15")),
                    new SampleSection("4", "30304", "Dr. Jawaher", true, sunTue("14:30", "15:45")))),
            new SampleCourse("STAT 220", "الاحتمالات", "Probability", 3, List.of(
                    new SampleSection("1", "30401", "Dr. Lama", true, thursday("08:00", "10:45")),
                    new SampleSection("2", "30402", "Dr. Lama", true, monWed("09:30", "10:45")),
                    new SampleSection("3", "30403", "Dr. Shahad", true, sunTue("08:00", "09:15")),
                    new SampleSection("4", "30404", "Dr. Shahad", true, thursday("11:00", "13:45")))),
            new SampleCourse("ARAB 103", "التحرير العربي", "Arabic Writing", 2, List.of(
                    new SampleSection("1", "30501", "Dr. Maha", true, List.of(new SampleMeeting(SUNDAY, "14:30", "16:10"))),
                    new SampleSection("2", "30502", "Dr. Maha", true, List.of(new SampleMeeting(TUESDAY, "14:30", "16:10"))),
                    new SampleSection("3", "30503", "Dr. Asma", false, List.of(new SampleMeeting(MONDAY, "08:00", "09:40"))),
                    new SampleSection("4", "30504", "Dr. Asma", true, List.of(new SampleMeeting(WEDNESDAY, "13:00", "14:40"))))),
            new SampleCourse("IC 104", "الثقافة الإسلامية", "Islamic Culture", 2, List.of(
                    new SampleSection("1", "30601", "Dr. Hind", true, thursday("11:00", "12:40")),
                    new SampleSection("2", "30602", "Dr. Hind", true, thursday("13:00", "14:40")),
                    new SampleSection("3", "30603", "Dr. Wafa", true, List.of(new SampleMeeting(SUNDAY, "11:00", "12:40"))),
                    new SampleSection("4", "30604", "Dr. Wafa", false, List.of(new SampleMeeting(MONDAY, "14:30", "16:10"))))));

    private final PlanRepository plans;
    private final CourseRepository courses;
    private final UserRepository users;
    private final ScheduleService schedules;

    public DemoService(PlanRepository plans, CourseRepository courses, UserRepository users, ScheduleService schedules) {
        this.plans = plans;
        this.courses = courses;
        this.users = users;
        this.schedules = schedules;
    }

    @Transactional
    public long createSamplePlan(AuthUser me) {
        plans.deleteAll(plans.findByOwnerIdAndSampleTrue(me.id()));
        plans.flush();

        boolean ar = "ar".equals(LocaleContextHolder.getLocale().getLanguage());
        Plan plan = new Plan(users.getReferenceById(me.id()), ar ? "خطة تجريبية" : "Sample plan");
        plan.updateDetails(plan.getName(), ar ? "جامعة تجريبية" : "Sample University", ar ? "الفصل الأول" : "Fall term",
                Plan.DEFAULT_WEEK);
        plan.updatePreferences(8 * 60, 15 * 60, java.util.Set.of(WEDNESDAY), false);
        plan.markAsSample();
        plans.save(plan);

        for (SampleCourse c : SAMPLE) {
            Course course = new Course(plan, c.code(), ar ? c.nameAr() : c.nameEn(), c.credits());
            for (SampleSection s : c.sections()) {
                Section section = course.addSection(s.number(), s.crn(), s.instructor(),
                        s.open() ? SectionStatus.OPEN : SectionStatus.CLOSED);
                for (SampleMeeting m : s.meetings()) {
                    section.addMeeting(m.day(), minutes(m.start()), minutes(m.end()), null);
                }
            }
            courses.save(course);
        }
        courses.flush();

        ScheduleDtos.GenerateResponse generated = schedules.generate(plan.getId(),
                new ScheduleDtos.GenerateRequest(null, null, 1), me);
        if (!generated.schedules().isEmpty()) {
            List<Long> ids = generated.schedules().get(0).sections().stream()
                    .map(ScheduleDtos.ScheduleSectionDto::sectionId).toList();
            schedules.save(plan.getId(), new ScheduleDtos.SaveScheduleRequest(ar ? "الجدول المقترح" : "Suggested schedule",
                    ids, true), me);
            choosePicks(plan.getId(), ids);
        }
        return plan.getId();
    }

    private void choosePicks(long planId, List<Long> pickedIds) {
        List<Course> all = courses.findByPlanIdOrderByCodeAsc(planId);
        List<Section> picked = new ArrayList<>();
        for (Course c : all) {
            for (Section s : c.getSections()) {
                if (pickedIds.contains(s.getId())) {
                    picked.add(s);
                }
            }
        }
        for (Course c : all) {
            int rank = 1;
            for (Section s : c.getSections()) {
                if (pickedIds.contains(s.getId())) {
                    s.setPickRank(0);
                } else if (rank <= 2 && s.isOpen() && fits(s, picked, c)) {
                    s.setPickRank(rank++);
                }
            }
        }
    }

    private static boolean fits(Section section, List<Section> picked, Course own) {
        for (Section other : picked) {
            if (other.getCourse() == own) {
                continue;
            }
            for (MeetingTime a : section.getMeetings()) {
                for (MeetingTime b : other.getMeetings()) {
                    if (a.getDay() == b.getDay() && a.getStartMinute() < b.getEndMinute()
                            && b.getStartMinute() < a.getEndMinute()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    static int minutes(String hhmm) {
        String[] p = hhmm.split(":");
        return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
    }
}
