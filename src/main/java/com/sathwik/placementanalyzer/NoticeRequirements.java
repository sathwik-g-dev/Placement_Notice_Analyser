package com.sathwik.placementanalyzer;

import java.util.List;

public record NoticeRequirements(
        String roleTitle,
        List<String> degrees,
        Integer graduationYear,
        Double minimumPercentage,
        Integer maximumActiveBacklogs,
        List<String> roleSkills,
        List<Evidence> evidence,
        List<String> reviewNotes
) {
    public NoticeRequirements {
        degrees = degrees == null ? List.of() : List.copyOf(degrees);
        roleSkills = roleSkills == null ? List.of() : List.copyOf(roleSkills);
        evidence = evidence == null ? List.of() : List.copyOf(evidence);
        reviewNotes = reviewNotes == null ? List.of() : List.copyOf(reviewNotes);
    }
}

record Evidence(String field, int page, String excerpt) {}
