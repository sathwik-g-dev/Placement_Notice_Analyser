package com.sathwik.placementanalyzer;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class EligibilityService {
    private final ResumeMatchService resumeMatchService;

    public EligibilityService(ResumeMatchService resumeMatchService) {
        this.resumeMatchService = resumeMatchService;
    }

    public EligibilityResult evaluate(NoticeRequirements requirements, StudentProfile profile) {
        if (requirements == null || profile == null) {
            throw new IllegalArgumentException("Requirements and student profile are both required.");
        }
        List<Check> checks = new ArrayList<>();
        List<String> notes = new ArrayList<>(requirements.reviewNotes());
        boolean failed = false;
        boolean unknown = false;

        if (requirements.degrees().isEmpty()) {
            checks.add(new Check("Degree", "PASS", "No degree restriction specified in notice (Open to all degrees)."));
        } else if (blank(profile.degree())) {
            checks.add(new Check("Degree", "REVIEW", "Add your degree to compare with " + String.join(", ", requirements.degrees()) + "."));
            unknown = true;
        } else {
            boolean matches = requirements.degrees().stream().anyMatch(d -> normalize(d).equals(normalize(profile.degree()))
                    || normalize(profile.degree()).contains(normalize(d)));
            checks.add(new Check("Degree", matches ? "PASS" : "FAIL", matches
                    ? "Your degree matches the requirement."
                    : "Your degree is " + profile.degree() + "; notice asks for " + String.join(", ", requirements.degrees()) + "."));
            failed |= !matches;
        }

        if (requirements.graduationYear() == null) {
            checks.add(new Check("Graduation year", "PASS", "No batch year restriction specified (Open to all batches)."));
        } else if (profile.graduationYear() == null) {
            checks.add(new Check("Graduation year", "REVIEW", "Enter your graduation year."));
            unknown = true;
        } else {
            boolean matches = requirements.graduationYear().equals(profile.graduationYear());
            checks.add(new Check("Graduation year", matches ? "PASS" : "FAIL", matches
                    ? "Your passing year matches " + requirements.graduationYear() + "."
                    : "Your year is " + profile.graduationYear() + "; notice asks for " + requirements.graduationYear() + "."));
            failed |= !matches;
        }

        if (requirements.minimumPercentage() == null) {
            checks.add(new Check("Minimum cutoff", "PASS", "No minimum CGPA or percentage specified by employer (Open criteria)."));
        } else if (profile.percentage() == null) {
            checks.add(new Check("Minimum cutoff", "REVIEW", "Enter your percentage or CGPA score."));
            unknown = true;
        } else {
            boolean isCgpa = requirements.minimumPercentage() <= 10.0;
            boolean matches = profile.percentage() >= requirements.minimumPercentage();
            String metric = isCgpa ? "CGPA" : "percentage";
            String reqStr = isCgpa ? String.format(Locale.ROOT, "%.1f", requirements.minimumPercentage()) : String.format(Locale.ROOT, "%.2f%%", requirements.minimumPercentage());
            String profStr = isCgpa ? String.format(Locale.ROOT, "%.1f", profile.percentage()) : String.format(Locale.ROOT, "%.2f%%", profile.percentage());

            checks.add(new Check(isCgpa ? "Minimum CGPA" : "Minimum percentage", matches ? "PASS" : "FAIL", matches
                    ? "Your " + metric + " (" + profStr + ") meets the " + reqStr + " minimum."
                    : "Your " + metric + " (" + profStr + ") is below the " + reqStr + " minimum."));
            failed |= !matches;
        }

        if (requirements.maximumActiveBacklogs() == null) {
            checks.add(new Check("Active backlogs", "PASS", "No backlog limit specified in notice (No restriction)."));
        } else if (profile.activeBacklogs() == null) {
            checks.add(new Check("Active backlogs", "REVIEW", "Enter your active backlog count."));
            unknown = true;
        } else {
            boolean matches = profile.activeBacklogs() <= requirements.maximumActiveBacklogs();
            checks.add(new Check("Active backlogs", matches ? "PASS" : "FAIL", matches
                    ? "Your backlog count is within the confirmed limit."
                    : "Your backlog count exceeds the limit of " + requirements.maximumActiveBacklogs() + "."));
            failed |= !matches;
        }

        List<String> skillGaps = requirements.roleSkills().stream()
                .filter(required -> profile.skills().stream().noneMatch(own -> normalize(own).equals(normalize(required))))
                .toList();

        boolean openCriteria = requirements.minimumPercentage() == null || requirements.maximumActiveBacklogs() == null;
        String status = failed ? "NOT_MATCHED" : unknown ? "NEEDS_REVIEW" : "MATCHED";
        String summary = switch (status) {
            case "NOT_MATCHED" -> "At least one eligibility rule does not match your profile.";
            case "NEEDS_REVIEW" -> "Please confirm missing profile details before applying.";
            default -> openCriteria
                    ? "Eligible to apply! The employer has open criteria; shortlisting will be determined primarily by your Resume ATS Match and Skills."
                    : "Your profile matches the confirmed eligibility rules. Shortlisting depends on your resume and interview performance.";
        };

        ResumeMatchService.ResumeAudit audit = resumeMatchService.audit(requirements, profile, profile.resumeText(), !failed && !unknown);

        return new EligibilityResult(status, summary, checks, skillGaps, notes, audit);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "");
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
