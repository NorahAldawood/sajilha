package com.sajjilha.plan;

import com.sajjilha.common.DayOfWeekSetConverter;
import com.sajjilha.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.DayOfWeek;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

@Entity
@Table(name = "plan")
public class Plan {
    public static final Set<DayOfWeek> DEFAULT_WEEK = EnumSet.of(
            DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id")
    private AppUser owner;

    @Column(nullable = false)
    private String name;

    private String university;

    private String term;

    @Convert(converter = DayOfWeekSetConverter.class)
    @Column(name = "working_days", nullable = false)
    private Set<DayOfWeek> workingDays = EnumSet.copyOf(DEFAULT_WEEK);

    @Column(name = "pref_start_minute")
    private Integer preferredStart;

    @Column(name = "pref_end_minute")
    private Integer preferredEnd;

    @Convert(converter = DayOfWeekSetConverter.class)
    @Column(name = "days_off", nullable = false)
    private Set<DayOfWeek> daysOff = EnumSet.noneOf(DayOfWeek.class);

    @Column(name = "strict_time_window", nullable = false)
    private boolean strictTimeWindow;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "is_sample", nullable = false)
    private boolean sample;

    @Version
    private int version;

    protected Plan() {
    }

    public Plan(AppUser owner, String name) {
        this.owner = owner;
        this.name = name;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void updateDetails(String name, String university, String term, Set<DayOfWeek> workingDays) {
        this.name = name;
        this.university = university;
        this.term = term;
        this.workingDays = EnumSet.copyOf(workingDays);
    }

    public void updatePreferences(Integer preferredStart, Integer preferredEnd, Set<DayOfWeek> daysOff,
                                  boolean strictTimeWindow) {
        this.preferredStart = preferredStart;
        this.preferredEnd = preferredEnd;
        this.daysOff = daysOff == null || daysOff.isEmpty() ? EnumSet.noneOf(DayOfWeek.class) : EnumSet.copyOf(daysOff);
        this.strictTimeWindow = strictTimeWindow;
    }

    public void markAsSample() {
        this.sample = true;
    }

    public boolean isSample() {
        return sample;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getUniversity() {
        return university;
    }

    public String getTerm() {
        return term;
    }

    public Set<DayOfWeek> getWorkingDays() {
        return workingDays;
    }

    public Integer getPreferredStart() {
        return preferredStart;
    }

    public Integer getPreferredEnd() {
        return preferredEnd;
    }

    public Set<DayOfWeek> getDaysOff() {
        return daysOff;
    }

    public boolean isStrictTimeWindow() {
        return strictTimeWindow;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
