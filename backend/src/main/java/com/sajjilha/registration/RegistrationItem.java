package com.sajjilha.registration;

import com.sajjilha.course.Course;
import com.sajjilha.course.Section;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "registration_item")
public class RegistrationItem {
    public enum Status { PENDING, NEEDS_ALTERNATIVE, REGISTERED, SKIPPED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id")
    private RegistrationSession session;

    @Column(nullable = false)
    private int position;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id")
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "planned_section_id")
    private Section plannedSection;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "final_section_id")
    private Section finalSection;

    @Column(name = "course_code", nullable = false)
    private String courseCode;

    @Column(name = "course_name", nullable = false)
    private String courseName;

    @Column(name = "credit_hours", nullable = false)
    private int creditHours;

    @Column(name = "planned_section_number")
    private String plannedSectionNumber;

    @Column(name = "planned_crn")
    private String plannedCrn;

    @Column(name = "final_section_number")
    private String finalSectionNumber;

    @Column(name = "final_crn")
    private String finalCrn;

    @Column(name = "alternative_tier")
    private String alternativeTier;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected RegistrationItem() {
    }

    public RegistrationItem(RegistrationSession session, int position, Section planned) {
        this.session = session;
        this.position = position;
        this.course = planned.getCourse();
        this.plannedSection = planned;
        this.courseCode = course.getCode();
        this.courseName = course.getName();
        this.creditHours = course.getCreditHours();
        this.plannedSectionNumber = planned.getSectionNumber();
        this.plannedCrn = planned.getCrn();
    }

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }

    public void markRegistered(Section section, String tier) {
        this.status = Status.REGISTERED;
        this.finalSection = section;
        this.finalSectionNumber = section.getSectionNumber();
        this.finalCrn = section.getCrn();
        this.alternativeTier = tier;
    }

    public void markNeedsAlternative() {
        this.status = Status.NEEDS_ALTERNATIVE;
    }

    public void skip() {
        this.status = Status.SKIPPED;
        this.finalSection = null;
        this.finalSectionNumber = null;
        this.finalCrn = null;
    }

    public void retry() {
        this.status = Status.PENDING;
    }

    public boolean isOpenForAction() {
        return status == Status.PENDING || status == Status.NEEDS_ALTERNATIVE;
    }

    public Long getId() {
        return id;
    }

    public RegistrationSession getSession() {
        return session;
    }

    public int getPosition() {
        return position;
    }

    public Status getStatus() {
        return status;
    }

    public Course getCourse() {
        return course;
    }

    public Section getPlannedSection() {
        return plannedSection;
    }

    public Section getFinalSection() {
        return finalSection;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public String getCourseName() {
        return courseName;
    }

    public int getCreditHours() {
        return creditHours;
    }

    public String getPlannedSectionNumber() {
        return plannedSectionNumber;
    }

    public String getPlannedCrn() {
        return plannedCrn;
    }

    public String getFinalSectionNumber() {
        return finalSectionNumber;
    }

    public String getFinalCrn() {
        return finalCrn;
    }

    public String getAlternativeTier() {
        return alternativeTier;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
