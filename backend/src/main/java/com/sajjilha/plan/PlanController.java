package com.sajjilha.plan;

import com.sajjilha.security.AuthUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/plans")
public class PlanController {
    private final PlanService service;

    public PlanController(PlanService service) {
        this.service = service;
    }

    @GetMapping
    public List<PlanDtos.PlanResponse> list(@AuthenticationPrincipal AuthUser me) {
        return service.list(me);
    }

    @PostMapping
    public ResponseEntity<PlanDtos.PlanResponse> create(@Valid @RequestBody PlanDtos.PlanRequest body,
                                                        @AuthenticationPrincipal AuthUser me) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(body, me));
    }

    @GetMapping("/{planId}")
    public PlanDtos.PlanResponse get(@PathVariable Long planId, @AuthenticationPrincipal AuthUser me) {
        return service.get(planId, me);
    }

    @PutMapping("/{planId}")
    public PlanDtos.PlanResponse update(@PathVariable Long planId, @Valid @RequestBody PlanDtos.PlanRequest body,
                                        @AuthenticationPrincipal AuthUser me) {
        return service.update(planId, body, me);
    }

    @PutMapping("/{planId}/preferences")
    public PlanDtos.PreferencesResponse updatePreferences(@PathVariable Long planId,
                                                          @Valid @RequestBody PlanDtos.PreferencesRequest body,
                                                          @AuthenticationPrincipal AuthUser me) {
        return service.updatePreferences(planId, body, me);
    }

    @DeleteMapping("/{planId}")
    public ResponseEntity<Void> delete(@PathVariable Long planId, @AuthenticationPrincipal AuthUser me) {
        service.delete(planId, me);
        return ResponseEntity.noContent().build();
    }
}
