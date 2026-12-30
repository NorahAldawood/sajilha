package com.sajjilha.schedule;

import com.sajjilha.plan.PlanDtos;
import com.sajjilha.security.AuthUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ScheduleController {
    private final ScheduleService service;

    public ScheduleController(ScheduleService service) {
        this.service = service;
    }

    @PostMapping("/api/plans/{planId}/schedules/generate")
    public ScheduleDtos.GenerateResponse generate(@PathVariable Long planId,
                                                  @Valid @RequestBody(required = false) ScheduleDtos.GenerateRequest body,
                                                  @AuthenticationPrincipal AuthUser me) {
        return service.generate(planId, body, me);
    }

    @PostMapping("/api/plans/{planId}/schedules/preview")
    public ScheduleDtos.PreviewResponse preview(@PathVariable Long planId,
                                                @Valid @RequestBody PlanDtos.PreferencesRequest body,
                                                @AuthenticationPrincipal AuthUser me) {
        return service.preview(planId, body, me);
    }

    @GetMapping("/api/plans/{planId}/schedules")
    public List<ScheduleDtos.SavedScheduleDto> list(@PathVariable Long planId, @AuthenticationPrincipal AuthUser me) {
        return service.list(planId, me);
    }

    @PostMapping("/api/plans/{planId}/schedules")
    public ResponseEntity<ScheduleDtos.SavedScheduleDto> save(@PathVariable Long planId,
                                                              @Valid @RequestBody ScheduleDtos.SaveScheduleRequest body,
                                                              @AuthenticationPrincipal AuthUser me) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.save(planId, body, me));
    }

    @GetMapping("/api/schedules/{scheduleId}")
    public ScheduleDtos.SavedScheduleDto get(@PathVariable Long scheduleId, @AuthenticationPrincipal AuthUser me) {
        return service.get(scheduleId, me);
    }

    @PostMapping("/api/schedules/{scheduleId}/select")
    public ScheduleDtos.SavedScheduleDto select(@PathVariable Long scheduleId, @AuthenticationPrincipal AuthUser me) {
        return service.selectSchedule(scheduleId, me);
    }

    @DeleteMapping("/api/schedules/{scheduleId}")
    public ResponseEntity<Void> delete(@PathVariable Long scheduleId, @AuthenticationPrincipal AuthUser me) {
        service.delete(scheduleId, me);
        return ResponseEntity.noContent().build();
    }
}
