package com.sathwik.placementanalyzer.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "evaluation_records")
public class EvaluationRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "student_id")
    private StudentProfileEntity student;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "notice_id")
    private JobNoticeEntity notice;

    @Column(nullable = false)
    private String status; // MATCHED, NOT_MATCHED, NEEDS_REVIEW

    @Column(columnDefinition = "TEXT")
    private String summary;

    @Column(columnDefinition = "TEXT")
    private String skillGaps;

    private LocalDateTime evaluatedAt;

    public EvaluationRecordEntity() {}

    public EvaluationRecordEntity(StudentProfileEntity student, JobNoticeEntity notice, String status, String summary, String skillGaps) {
        this.student = student;
        this.notice = notice;
        this.status = status;
        this.summary = summary;
        this.skillGaps = skillGaps;
    }

    @PrePersist
    public void onEvaluate() {
        this.evaluatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public StudentProfileEntity getStudent() { return student; }
    public void setStudent(StudentProfileEntity student) { this.student = student; }

    public JobNoticeEntity getNotice() { return notice; }
    public void setNotice(JobNoticeEntity notice) { this.notice = notice; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getSkillGaps() { return skillGaps; }
    public void setSkillGaps(String skillGaps) { this.skillGaps = skillGaps; }

    public LocalDateTime getEvaluatedAt() { return evaluatedAt; }
    public void setEvaluatedAt(LocalDateTime evaluatedAt) { this.evaluatedAt = evaluatedAt; }
}
