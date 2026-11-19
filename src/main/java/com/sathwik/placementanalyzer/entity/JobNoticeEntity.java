package com.sathwik.placementanalyzer.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "job_notices")
public class JobNoticeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(columnDefinition = "TEXT")
    private String companyName;

    @Column(columnDefinition = "TEXT")
    private String roleTitle;

    @Column(columnDefinition = "TEXT")
    private String eligibleDegrees;

    private Integer graduationYear;
    private Double minimumPercentage;
    private Integer maximumActiveBacklogs;

    @Column(columnDefinition = "TEXT")
    private String roleSkills;

    @Column(columnDefinition = "TEXT")
    private String rawNoticeText;

    private LocalDateTime createdAt;

    public JobNoticeEntity() {}

    public JobNoticeEntity(String companyName, String roleTitle, String eligibleDegrees, Integer graduationYear, Double minimumPercentage, Integer maximumActiveBacklogs, String roleSkills) {
        this.companyName = companyName;
        this.roleTitle = roleTitle;
        this.eligibleDegrees = eligibleDegrees;
        this.graduationYear = graduationYear;
        this.minimumPercentage = minimumPercentage;
        this.maximumActiveBacklogs = maximumActiveBacklogs;
        this.roleSkills = roleSkills;
    }

    @PrePersist
    public void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getRoleTitle() { return roleTitle; }
    public void setRoleTitle(String roleTitle) { this.roleTitle = roleTitle; }

    public String getEligibleDegrees() { return eligibleDegrees; }
    public void setEligibleDegrees(String eligibleDegrees) { this.eligibleDegrees = eligibleDegrees; }

    public Integer getGraduationYear() { return graduationYear; }
    public void setGraduationYear(Integer graduationYear) { this.graduationYear = graduationYear; }

    public Double getMinimumPercentage() { return minimumPercentage; }
    public void setMinimumPercentage(Double minimumPercentage) { this.minimumPercentage = minimumPercentage; }

    public Integer getMaximumActiveBacklogs() { return maximumActiveBacklogs; }
    public void setMaximumActiveBacklogs(Integer maximumActiveBacklogs) { this.maximumActiveBacklogs = maximumActiveBacklogs; }

    public String getRoleSkills() { return roleSkills; }
    public void setRoleSkills(String roleSkills) { this.roleSkills = roleSkills; }

    public String getRawNoticeText() { return rawNoticeText; }
    public void setRawNoticeText(String rawNoticeText) { this.rawNoticeText = rawNoticeText; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
