package com.sathwik.placementanalyzer;

import java.util.List;

public record StudentProfile(
        String degree,
        Integer graduationYear,
        Double percentage,
        Integer activeBacklogs,
        List<String> skills,
        String resumeText
) {
    public StudentProfile(String degree, Integer graduationYear, Double percentage, Integer activeBacklogs, List<String> skills) {
        this(degree, graduationYear, percentage, activeBacklogs, skills, null);
    }

    public StudentProfile {
        skills = skills == null ? List.of() : List.copyOf(skills);
    }
}
