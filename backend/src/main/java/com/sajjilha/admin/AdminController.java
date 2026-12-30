package com.sajjilha.admin;

import com.sajjilha.auth.AuthService;
import com.sajjilha.common.ApiException;
import com.sajjilha.security.AuthUser;
import com.sajjilha.user.AppUser;
import com.sajjilha.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
public class AdminController {
    private static final Logger log = LoggerFactory.getLogger(AdminController.class);
    static final int DAYS = 30;

    public record Day(LocalDate day, long count) {
    }

    public record Named(String name, long count) {
    }

    public record Stats(long registeredUsers, long guests, long activeLast7Days, long activeLast30Days,
                        long newUsersLast7Days, long plans, long courses, long sections,
                        long savedSchedules, long registrationSessions,
                        long completedRegistrations, long coursesRegistered, long coursesSkipped,
                        List<Day> signupsPerDay, List<Named> topUniversities) {
    }

    private final UserRepository users;
    private final AuthService auth;
    private final JdbcTemplate jdbc;

    public AdminController(UserRepository users, AuthService auth, JdbcTemplate jdbc) {
        this.users = users;
        this.auth = auth;
        this.jdbc = jdbc;
    }

    @GetMapping("/api/admin/stats")
    @Transactional(readOnly = true)
    public Stats stats(@AuthenticationPrincipal AuthUser me) {
        AppUser user = users.findById(me.id()).orElseThrow(() -> ApiException.notFound("page"));
        if (!auth.isAdmin(user)) {
            throw ApiException.notFound("page");
        }
        log.info("Admin statistics viewed by user {}", user.getId());

        List<Day> perDay = jdbc.query("""
                select d::date as day, count(u.id) as n
                from generate_series(current_date - (? - 1), current_date, interval '1 day') d
                left join app_user u on u.role = 'USER' and u.created_at::date = d::date
                group by d order by d
                """, (rs, i) -> new Day(rs.getObject("day", LocalDate.class), rs.getLong("n")), DAYS);
        List<Named> universities = jdbc.query("""
                select min(trim(university)) as name, count(*) as n from plan
                where university is not null and trim(university) <> '' and not is_sample
                group by lower(trim(university)) having count(*) >= 2
                order by n desc limit 10
                """, (rs, i) -> new Named(rs.getString("name"), rs.getLong("n")));

        return new Stats(
                count("select count(*) from app_user where role = 'USER'"),
                count("select count(*) from app_user where role = 'GUEST'"),
                count("select count(*) from app_user where last_active_at > now() - interval '7 days'"),
                count("select count(*) from app_user where last_active_at > now() - interval '30 days'"),
                count("select count(*) from app_user where role = 'USER' and created_at > now() - interval '7 days'"),
                count("select count(*) from plan where not is_sample"),
                count("select count(*) from course"),
                count("select count(*) from section"),
                count("select count(*) from saved_schedule"),
                count("select count(*) from registration_session"),
                count("select count(*) from registration_session where status = 'COMPLETED'"),
                count("select count(*) from registration_item where status = 'REGISTERED'"),
                count("select count(*) from registration_item where status = 'SKIPPED'"),
                perDay, universities);
    }

    private long count(String sql) {
        Long n = jdbc.queryForObject(sql, Long.class);
        return n == null ? 0 : n;
    }
}
