package com.sajjilha.course;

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
import jakarta.persistence.Table;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "section")
public class Section {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id")
    private Course course;

    @Column(name = "section_number", nullable = false)
    private String sectionNumber;

    private String crn;

    private String instructor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SectionStatus status = SectionStatus.OPEN;

    @Column(name = "pick_rank")
    private Integer pickRank;

    @OneToMany(mappedBy = "section", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<MeetingTime> meetings = new ArrayList<>();

    protected Section() {
    }

    Section(Course course, String sectionNumber, String crn, String instructor, SectionStatus status) {
        this.course = course;
        update(sectionNumber, crn, instructor, status);
    }

    public final void update(String sectionNumber, String crn, String instructor, SectionStatus status) {
        this.sectionNumber = sectionNumber;
        this.crn = crn;
        this.instructor = instructor;
        this.status = status == null ? SectionStatus.OPEN : status;
    }

    public void replaceMeetings(List<MeetingTime.Spec> specs) {
        meetings.clear();
        for (MeetingTime.Spec spec : specs) {
            meetings.add(new MeetingTime(this, spec.day(), spec.startMinute(), spec.endMinute(), spec.location()));
        }
    }

    public void addMeeting(DayOfWeek day, int start, int end, String location) {
        meetings.add(new MeetingTime(this, day, start, end, location));
    }

    public void setStatus(SectionStatus status) {
        this.status = status;
    }

    public boolean isOpen() {
        return status == SectionStatus.OPEN;
    }

    public Long getId() {
        return id;
    }

    public Course getCourse() {
        return course;
    }

    public String getSectionNumber() {
        return sectionNumber;
    }

    public String getCrn() {
        return crn;
    }

    public String getInstructor() {
        return instructor;
    }

    public SectionStatus getStatus() {
        return status;
    }

    public Integer getPickRank() {
        return pickRank;
    }

    public void setPickRank(Integer pickRank) {
        this.pickRank = pickRank;
    }

    public boolean isBackup() {
        return pickRank != null && pickRank > 0;
    }

    public List<MeetingTime> getMeetings() {
        return meetings;
    }
}
