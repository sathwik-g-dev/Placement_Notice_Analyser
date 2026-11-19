package com.sathwik.placementanalyzer;

import java.util.List;

public record EligibilityResult(
        String status,
        String summary,
        List<Check> checks,
        List<String> skillGaps,
        List<String> reviewNotes,
        ResumeMatchService.ResumeAudit audit
) {
    public EligibilityResult(String status, String summary, List<Check> checks, List<String> skillGaps, List<String> reviewNotes) {
        this(status, summary, checks, skillGaps, reviewNotes, null);
    }

    public EligibilityResult {
        checks = checks == null ? List.of() : List.copyOf(checks);
        skillGaps = skillGaps == null ? List.of() : List.copyOf(skillGaps);
        reviewNotes = reviewNotes == null ? List.of() : List.copyOf(reviewNotes);
    }
}

record Check(String requirement, String status, String detail) {}
