package com.sajjilha.course;

import com.sajjilha.security.AuthUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class CourseController {
    private final CourseService service;

    public CourseController(CourseService service) {
        this.service = service;
    }

    @GetMapping("/api/plans/{planId}/courses")
    public List<CourseDtos.CourseResponse> list(@PathVariable Long planId, @AuthenticationPrincipal AuthUser me) {
        return service.list(planId, me);
    }

    @PostMapping("/api/plans/{planId}/courses")
    public ResponseEntity<CourseDtos.CourseResponse> create(@PathVariable Long planId,
                                                            @Valid @RequestBody CourseDtos.CourseRequest body,
                                                            @AuthenticationPrincipal AuthUser me) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(planId, body, me));
    }

    @GetMapping("/api/courses/{courseId}")
    public CourseDtos.CourseResponse get(@PathVariable Long courseId, @AuthenticationPrincipal AuthUser me) {
        return service.get(courseId, me);
    }

    @PutMapping("/api/courses/{courseId}")
    public CourseDtos.CourseResponse update(@PathVariable Long courseId, @Valid @RequestBody CourseDtos.CourseRequest body,
                                            @AuthenticationPrincipal AuthUser me) {
        return service.update(courseId, body, me);
    }

    @DeleteMapping("/api/courses/{courseId}")
    public ResponseEntity<Void> delete(@PathVariable Long courseId, @AuthenticationPrincipal AuthUser me) {
        service.delete(courseId, me);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/api/courses/{courseId}/included")
    public CourseDtos.CourseResponse setIncluded(@PathVariable Long courseId,
                                                 @Valid @RequestBody CourseDtos.IncludedRequest body,
                                                 @AuthenticationPrincipal AuthUser me) {
        return service.setIncluded(courseId, body.included(), me);
    }

    @PutMapping("/api/courses/{courseId}/picks")
    public CourseDtos.CourseResponse setPicks(@PathVariable Long courseId,
                                              @Valid @RequestBody CourseDtos.PicksRequest body,
                                              @AuthenticationPrincipal AuthUser me) {
        return service.setPicks(courseId, body, me);
    }

    @PatchMapping("/api/sections/{sectionId}/status")
    public CourseDtos.SectionResponse setStatus(@PathVariable Long sectionId,
                                                @Valid @RequestBody CourseDtos.SectionStatusRequest body,
                                                @AuthenticationPrincipal AuthUser me) {
        return service.setSectionStatus(sectionId, body.status(), me);
    }
}
