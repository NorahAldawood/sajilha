package com.sajjilha.plan;

import com.sajjilha.common.ApiException;
import com.sajjilha.config.AppProperties;
import com.sajjilha.course.CourseRepository;
import com.sajjilha.security.AuthUser;
import com.sajjilha.user.AppUser;
import com.sajjilha.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PlanService {
    private final PlanRepository plans;
    private final CourseRepository courses;
    private final UserRepository users;
    private final AppProperties props;

    public PlanService(PlanRepository plans, CourseRepository courses, UserRepository users, AppProperties props) {
        this.plans = plans;
        this.courses = courses;
        this.users = users;
        this.props = props;
    }

    @Transactional(readOnly = true)
    public Plan requireOwned(Long planId, AuthUser me) {
        return plans.findByIdAndOwnerId(planId, me.id()).orElseThrow(() -> ApiException.notFound("plan"));
    }

    @Transactional(readOnly = true)
    public List<PlanDtos.PlanResponse> list(AuthUser me) {
        return plans.findByOwnerIdOrderByUpdatedAtDesc(me.id()).stream()
                .map(p -> PlanMapper.toResponse(p, courses.countByPlanId(p.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public PlanDtos.PlanResponse get(Long planId, AuthUser me) {
        Plan p = requireOwned(planId, me);
        return PlanMapper.toResponse(p, courses.countByPlanId(p.getId()));
    }

    @Transactional
    public PlanDtos.PlanResponse create(PlanDtos.PlanRequest req, AuthUser me) {
        if (plans.countByOwnerId(me.id()) >= props.guest().maxPlansPerAccount()) {
            throw ApiException.unprocessable("TOO_MANY_PLANS", props.guest().maxPlansPerAccount());
        }
        AppUser owner = users.getReferenceById(me.id());
        Plan p = new Plan(owner, req.name().trim());
        apply(p, req);
        return PlanMapper.toResponse(plans.save(p), 0);
    }

    @Transactional
    public PlanDtos.PlanResponse update(Long planId, PlanDtos.PlanRequest req, AuthUser me) {
        Plan p = requireOwned(planId, me);
        apply(p, req);
        return PlanMapper.toResponse(p, courses.countByPlanId(p.getId()));
    }

    @Transactional
    public PlanDtos.PreferencesResponse updatePreferences(Long planId, PlanDtos.PreferencesRequest req, AuthUser me) {
        Plan p = requireOwned(planId, me);
        p.updatePreferences(req.preferredStart(), req.preferredEnd(), req.daysOff(), req.strictTimeWindow());
        return PlanMapper.toPreferences(p);
    }

    @Transactional
    public void delete(Long planId, AuthUser me) {
        plans.delete(requireOwned(planId, me));
    }

    private static void apply(Plan p, PlanDtos.PlanRequest req) {
        p.updateDetails(req.name().trim(), blankToNull(req.university()), blankToNull(req.term()),
                req.workingDays());
    }

    static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
