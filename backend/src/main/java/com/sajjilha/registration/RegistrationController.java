package com.sajjilha.registration;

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

@RestController
public class RegistrationController {
    private final RegistrationService service;

    public RegistrationController(RegistrationService service) {
        this.service = service;
    }

    @PostMapping("/api/schedules/{scheduleId}/registration")
    public ResponseEntity<RegistrationDtos.SessionDto> start(@PathVariable Long scheduleId,
                                                             @AuthenticationPrincipal AuthUser me) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.start(scheduleId, me));
    }

    @GetMapping("/api/plans/{planId}/registration/active")
    public ResponseEntity<RegistrationDtos.SessionDto> active(@PathVariable Long planId,
                                                              @AuthenticationPrincipal AuthUser me) {
        return service.active(planId, me).map(ResponseEntity::ok).orElse(ResponseEntity.noContent().build());
    }

    @GetMapping("/api/registration/{sessionId}")
    public RegistrationDtos.SessionDto get(@PathVariable Long sessionId, @AuthenticationPrincipal AuthUser me) {
        return service.get(sessionId, me);
    }

    @PostMapping("/api/registration/{sessionId}/items/{itemId}/registered")
    public RegistrationDtos.SessionDto registered(@PathVariable Long sessionId, @PathVariable Long itemId,
                                                  @AuthenticationPrincipal AuthUser me) {
        return service.markRegistered(sessionId, itemId, me);
    }

    @PostMapping("/api/registration/{sessionId}/items/{itemId}/unavailable")
    public RegistrationDtos.AlternativesDto unavailable(@PathVariable Long sessionId, @PathVariable Long itemId,
                                                        @AuthenticationPrincipal AuthUser me) {
        return service.markUnavailable(sessionId, itemId, me);
    }

    @GetMapping("/api/registration/{sessionId}/items/{itemId}/alternatives")
    public RegistrationDtos.AlternativesDto alternatives(@PathVariable Long sessionId, @PathVariable Long itemId,
                                                         @AuthenticationPrincipal AuthUser me) {
        return service.alternatives(sessionId, itemId, me);
    }

    @PostMapping("/api/registration/{sessionId}/items/{itemId}/accept-alternative")
    public RegistrationDtos.SessionDto accept(@PathVariable Long sessionId, @PathVariable Long itemId,
                                              @Valid @RequestBody RegistrationDtos.AcceptAlternativeRequest body,
                                              @AuthenticationPrincipal AuthUser me) {
        return service.acceptAlternative(sessionId, itemId, body.sectionId(), me);
    }

    @PostMapping("/api/registration/{sessionId}/items/{itemId}/skip")
    public RegistrationDtos.SessionDto skip(@PathVariable Long sessionId, @PathVariable Long itemId,
                                            @AuthenticationPrincipal AuthUser me) {
        return service.skip(sessionId, itemId, me);
    }

    @PostMapping("/api/registration/{sessionId}/items/{itemId}/retry")
    public RegistrationDtos.SessionDto retry(@PathVariable Long sessionId, @PathVariable Long itemId,
                                             @AuthenticationPrincipal AuthUser me) {
        return service.retry(sessionId, itemId, me);
    }

    @PostMapping("/api/registration/{sessionId}/complete")
    public RegistrationDtos.SummaryDto complete(@PathVariable Long sessionId, @AuthenticationPrincipal AuthUser me) {
        return service.complete(sessionId, me);
    }

    @GetMapping("/api/registration/{sessionId}/summary")
    public RegistrationDtos.SummaryDto summary(@PathVariable Long sessionId, @AuthenticationPrincipal AuthUser me) {
        return service.summary(sessionId, me);
    }

    @DeleteMapping("/api/registration/{sessionId}")
    public ResponseEntity<Void> abandon(@PathVariable Long sessionId, @AuthenticationPrincipal AuthUser me) {
        service.abandon(sessionId, me);
        return ResponseEntity.noContent().build();
    }
}
