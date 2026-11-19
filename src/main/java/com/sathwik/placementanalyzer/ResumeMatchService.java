package com.sathwik.placementanalyzer;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;

@Service
public class ResumeMatchService {

    public ResumeAudit audit(NoticeRequirements requirements, StudentProfile profile, String resumeText, boolean hardCriteriaPassed) {
        List<String> requiredSkills = requirements != null && requirements.roleSkills() != null
                ? requirements.roleSkills()
                : List.of();

        List<String> studentSkills = profile != null && profile.skills() != null
                ? profile.skills()
                : List.of();

        String fullResume = (resumeText != null ? resumeText : "") + " " + String.join(" ", studentSkills);

        List<String> matchedSkills = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();

        for (String req : requiredSkills) {
            boolean present = studentSkills.stream().anyMatch(s -> normalize(s).equals(normalize(req)))
                    || (resumeText != null && Pattern.compile("(?i)\\b" + Pattern.quote(req) + "\\b").matcher(resumeText).find());

            if (present) {
                matchedSkills.add(req);
            } else {
                missingSkills.add(req);
            }
        }

        int total = requiredSkills.size();
        int matchPct = total == 0 ? 100 : (int) Math.round(((double) matchedSkills.size() / total) * 100);

        String likelihood;
        String rationale;

        if (!hardCriteriaPassed) {
            likelihood = "LOW";
            rationale = "Even with matching skills, the placement portal's automated filter will eliminate you on hard eligibility rules (Degree / CGPA / Backlogs) before recruiter review.";
        } else if (matchPct >= 70) {
            likelihood = "HIGH";
            rationale = "Strong alignment! You meet all hard filters and your resume covers " + matchPct + "% of the key skills required by this role.";
        } else if (matchPct >= 40) {
            likelihood = "MODERATE";
            rationale = "You are eligible to sit for the exam, but your resume only covers " + matchPct + "% of the technical keywords. You may face stiff competition during technical screening.";
        } else {
            likelihood = "LOW";
            rationale = "You meet portal eligibility, but your resume lacks most technical keywords requested (" + matchPct + "% match). High risk of ATS rejection in resume screening.";
        }

        List<String> alerts = new ArrayList<>();
        // Tech stack mismatch detections:
        boolean noticeHasJava = requiredSkills.stream().anyMatch(s -> s.equalsIgnoreCase("Java") || s.equalsIgnoreCase("Spring Boot"));
        boolean studentHasJava = fullResume.toLowerCase(Locale.ROOT).contains("java") || fullResume.toLowerCase(Locale.ROOT).contains("spring");
        boolean studentHasPython = fullResume.toLowerCase(Locale.ROOT).contains("python");

        if (noticeHasJava && !studentHasJava && studentHasPython) {
            alerts.add("Tech Stack Shift Alert: Employer builds on Java / Spring Boot, but your profile highlights Python. Consider adding Java or Object-Oriented Programming projects to your resume.");
        }

        boolean noticeHasAi = requiredSkills.stream().anyMatch(s -> s.equalsIgnoreCase("PyTorch") || s.equalsIgnoreCase("TensorFlow") || s.equalsIgnoreCase("Machine Learning") || s.equalsIgnoreCase("Deep Learning"));
        boolean studentHasAi = fullResume.toLowerCase(Locale.ROOT).contains("pytorch") || fullResume.toLowerCase(Locale.ROOT).contains("tensorflow") || fullResume.toLowerCase(Locale.ROOT).contains("machine learning");
        boolean studentHasWeb = fullResume.toLowerCase(Locale.ROOT).contains("react") || fullResume.toLowerCase(Locale.ROOT).contains("javascript") || fullResume.toLowerCase(Locale.ROOT).contains("html");

        if (noticeHasAi && !studentHasAi && studentHasWeb) {
            alerts.add("Domain Shift Alert: This is an AI/ML specialized opening, but your resume focuses on Web Development. Mention any academic ML coursework, kaggle, or personal models to avoid screening rejection.");
        }

        List<String> actionItems = new ArrayList<>();
        if (!missingSkills.isEmpty()) {
            actionItems.add("Incorporate missing keywords into your resume projects: " + String.join(", ", missingSkills));
        }
        if (matchPct < 60 && hardCriteriaPassed) {
            actionItems.add("Review the primary role skills before the technical test: employers often design coding MCQs around their exact JD stack.");
        }
        if (actionItems.isEmpty()) {
            actionItems.add("Your resume is well-tailored for this drive! Focus on DSA and core interview questions.");
        }

        return new ResumeAudit(
                matchPct,
                likelihood,
                rationale,
                matchedSkills,
                missingSkills,
                alerts,
                actionItems
        );
    }

    private String normalize(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "");
    }

    public record ResumeAudit(
            int matchPercentage,
            String shortlistLikelihood,
            String likelihoodRationale,
            List<String> matchedSkills,
            List<String> missingSkills,
            List<String> alerts,
            List<String> actionItems
    ) {}
}
