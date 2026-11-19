package com.sathwik.placementanalyzer.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "student_profiles")
public class StudentProfileEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName = "Student";

    @Column(nullable = false, unique = true)
    private String email;

    private String degree;
    private Integer graduationYear;
    private Double percentage;
    private Integer activeBacklogs;

    @Column(length = 1000)
    private String skills;

    @Column(columnDefinition = "TEXT")
    private String resumeText;

    private String resumeFileName;

    private LocalDateTime updatedAt;

    public StudentProfileEntity() {}

    public StudentProfileEntity(String fullName, String email, String degree, Integer graduationYear, Double percentage, Integer activeBacklogs, String skills) {
        this.fullName = fullName;
        this.email = email;
        this.degree = degree;
        this.graduationYear = graduationYear;
        this.percentage = percentage;
        this.activeBacklogs = activeBacklogs;
        this.skills = skills;
    }

    @PrePersist
    @PreUpdate
    public void onSave() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getDegree() { return degree; }
    public void setDegree(String degree) { this.degree = degree; }

    public Integer getGraduationYear() { return graduationYear; }
    public void setGraduationYear(Integer graduationYear) { this.graduationYear = graduationYear; }

    public Double getPercentage() { return percentage; }
    public void setPercentage(Double percentage) { this.percentage = percentage; }

    public Integer getActiveBacklogs() { return activeBacklogs; }
    public void setActiveBacklogs(Integer activeBacklogs) { this.activeBacklogs = activeBacklogs; }

    public String getSkills() { return skills; }
    public void setSkills(String skills) { this.skills = skills; }

    public String getResumeText() { return resumeText; }
    public void setResumeText(String resumeText) { this.resumeText = resumeText; }

    public String getResumeFileName() { return resumeFileName; }
    public void setResumeFileName(String resumeFileName) { this.resumeFileName = resumeFileName; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
