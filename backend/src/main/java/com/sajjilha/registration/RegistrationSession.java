package com.sajjilha.registration;

import com.sajjilha.plan.Plan;
import com.sajjilha.schedule.SavedSchedule;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Entity
@Table(name = "registration_session")
public class RegistrationSession {
    public enum Status { ACTIVE, COMPLETED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id")
    private Plan plan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schedule_id")
    private SavedSchedule schedule;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.ACTIVE;

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Version
    private int version;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<RegistrationItem> items = new ArrayList<>();

    protected RegistrationSession() {
    }

    public RegistrationSession(Plan plan, SavedSchedule schedule) {
        this.plan = plan;
        this.schedule = schedule;
    }

    @PrePersist
    void onCreate() {
        startedAt = Instant.now();
    }

    public void addItem(RegistrationItem item) {
        items.add(item);
    }

    public Optional<RegistrationItem> currentItem() {
        return items.stream()
                .filter(i -> i.getStatus() == RegistrationItem.Status.PENDING
                        || i.getStatus() == RegistrationItem.Status.NEEDS_ALTERNATIVE)
                .findFirst();
    }

    public void complete() {
        status = Status.COMPLETED;
        completedAt = Instant.now();
    }

    public void reopen() {
        status = Status.ACTIVE;
        completedAt = null;
    }

    public boolean isActive() {
        return status == Status.ACTIVE;
    }

    public Long getId() {
        return id;
    }

    public Plan getPlan() {
        return plan;
    }

    public SavedSchedule getSchedule() {
        return schedule;
    }

    public Status getStatus() {
        return status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public List<RegistrationItem> getItems() {
        return items;
    }
}
