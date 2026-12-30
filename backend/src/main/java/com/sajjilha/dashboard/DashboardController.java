package com.sajjilha.dashboard;

import com.sajjilha.security.AuthUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DashboardController {
    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/api/plans/{planId}/dashboard")
    public DashboardService.PlanDashboard planDashboard(@PathVariable Long planId, @AuthenticationPrincipal AuthUser me) {
        return service.forPlan(planId, me);
    }
}
