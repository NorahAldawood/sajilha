package com.sajjilha.course;

import com.sajjilha.plan.Plan;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "course")
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id")
    private Plan plan;

    @Column(nullable = false)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(name = "credit_hours", nullable = false)
    private int creditHours;

    @Column(nullable = false)
    private boolean included = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sectionNumber ASC")
    private List<Section> sections = new ArrayList<>();

    protected Course() {
    }

    public Course(Plan plan, String code, String name, int creditHours) {
        this.plan = plan;
        update(code, name, creditHours);
    }

    public boolean isIncluded() {
        return included;
    }

    public void setIncluded(boolean included) {
        this.included = included;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public final void update(String code, String name, int creditHours) {
        this.code = code;
        this.name = name;
        this.creditHours = creditHours;
    }

    public Section addSection(String sectionNumber, String crn, String instructor, SectionStatus status) {
        Section s = new Section(this, sectionNumber, crn, instructor, status);
        sections.add(s);
        return s;
    }

    public void removeSection(Section section) {
        sections.remove(section);
    }

    public Long getId() {
        return id;
    }

    public Plan getPlan() {
        return plan;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public int getCreditHours() {
        return creditHours;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<Section> getSections() {
        return sections;
    }
}
