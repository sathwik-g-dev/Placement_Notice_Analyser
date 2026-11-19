package com.sathwik.placementanalyzer;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class NoticeAnalysisService {
    private static final Pattern YEAR = Pattern.compile("\\b(20\\d{2})\\b");
    private static final Pattern PERCENTAGE = Pattern.compile("(?i)(?:cutoff|cut-off|minimum|min\\.?|at least|above|>=|marks?|aggregate|percentage|score|criteria|eligibility)\\s*[:\\-–]?\\s*(\\d{1,3}(?:\\.\\d{1,2})?)\\s*(?:%|percent\\b)|(\\d{1,3}(?:\\.\\d{1,2})?)\\s*(?:%|percent\\b)");
    private static final Pattern CGPA = Pattern.compile("(?i)(?:(?:cutoff|cut-off|minimum|min\\.?|at least|above|>=|criteria|score|eligibility)\\s*[:\\-–]?\\s*(\\d{1,2}(?:\\.\\d{1,2})?)\\s*(?:cgpa|gpa\\b)|(?:cgpa|gpa)\\s*[:\\-–]?\\s*(?:above|minimum|min\\.?|at least|>=|of|is)?\\s*(\\d{1,2}(?:\\.\\d{1,2})?)|(\\d{1,2}(?:\\.\\d{1,2})?)\\s*(?:cgpa|gpa\\b))");
    private static final Pattern BACKLOG_ZERO = Pattern.compile("(?i)(?:no|zero|without)\\s+(?:active\\s+)?backlogs?|backlogs?\\s*(?:count)?\\s*[:\\-–=]?\\s*(?:should be|must be|=|:)?\\s*0\\b");
    private static final Pattern BACKLOG_COUNT = Pattern.compile("(?i)(?:maximum|max\\.?|up to|not more than|backlogs?\\s*[:\\-–=]?\\s*(?:max|maximum)?)\\s*[:\\-–=]?\\s*(\\d+)\\s*(?:active\\s+)?backlogs?|backlogs?\\s*[:\\-–=]?\\s*(\\d+)\\b");

    private static final java.util.Map<String, Pattern> DEGREE_PATTERNS = new java.util.LinkedHashMap<>();
    static {
        DEGREE_PATTERNS.put("B.Tech", Pattern.compile("(?i)\\b(?:B\\.?\\s*Tech(?:nology)?|BTech)\\b"));
        DEGREE_PATTERNS.put("B.E.", Pattern.compile("(?:(?i)\\bB\\.?\\s*E\\.?\\b|(?i)\\bBachelor\\s+of\\s+Engineering\\b|\\bBE\\b)"));
        DEGREE_PATTERNS.put("M.Tech", Pattern.compile("(?i)\\b(?:M\\.?\\s*Tech(?:nology)?|MTech)\\b"));
        DEGREE_PATTERNS.put("MS", Pattern.compile("(?i)\\b(?:M\\.?\\s*S\\.?|Master\\s+of\\s+Science|MS)\\b"));
        DEGREE_PATTERNS.put("MCA", Pattern.compile("(?i)\\b(?:M\\.?\\s*C\\.?\\s*A\\.?|Master\\s+of\\s+Computer\\s+Applications?|MCA)\\b"));
        DEGREE_PATTERNS.put("BCA", Pattern.compile("(?i)\\b(?:B\\.?\\s*C\\.?\\s*A\\.?|Bachelor\\s+of\\s+Computer\\s+Applications?|BCA)\\b"));
        DEGREE_PATTERNS.put("M.Sc", Pattern.compile("(?i)\\b(?:M\\.?\\s*Sc\\.?|MSc)\\b"));
        DEGREE_PATTERNS.put("B.Sc", Pattern.compile("(?i)\\b(?:B\\.?\\s*Sc\\.?|BSc)\\b"));
        DEGREE_PATTERNS.put("MBA", Pattern.compile("(?i)\\b(?:M\\.?\\s*B\\.?\\s*A\\.?|MBA)\\b"));
        DEGREE_PATTERNS.put("B.Com", Pattern.compile("(?i)\\b(?:B\\.?\\s*Com\\.?|BCom)\\b"));
    }

    private static final List<String> SKILLS = List.of(
            "Python", "PyTorch", "TensorFlow", "Keras", "NumPy", "Pandas", "Scikit-learn",
            "Machine Learning", "Deep Learning", "Neural Networks", "Computer Vision", "NLP",
            "Java", "Spring Boot", "SQL", "MySQL", "PostgreSQL", "MongoDB",
            "JavaScript", "TypeScript", "React", "Node.js", "REST API", "HTML", "CSS",
            "C++", "Data Structures", "Algorithms", "OOP",
            "Git", "Docker", "Kubernetes", "AWS", "Azure", "GCP", "Google Cloud",
            "Cloud Computing", "Cloud", "DevOps", "Linux", "Django", "FastAPI"
    );

    public NoticeAnalysis analyze(byte[] pdfBytes) throws IOException {
        return analyzePages(extractPages(pdfBytes), false);
    }

    public NoticeAnalysis analyzeText(String noticeText) {
        if (noticeText == null || noticeText.isBlank()) {
            throw new IllegalArgumentException("Paste the job details first.");
        }
        String cleaned = noticeText.replace('\u00a0', ' ').trim();
        return analyzePages(List.of(cleaned), true);
    }

    private NoticeAnalysis analyzePages(List<String> pages, boolean pastedText) {
        String fullText = String.join("\n", pages).replace('\u00a0', ' ');
        if (fullText.isBlank()) {
            throw new IllegalArgumentException("No selectable text found");
        }

        List<Evidence> evidence = new ArrayList<>();
        List<String> notes = new ArrayList<>();
        String role = extractOpportunityTitle(fullText);
        addEvidenceIfFound(evidence, "Role title", role, pages, pastedText);

        Set<String> degrees = new LinkedHashSet<>();
        for (var entry : DEGREE_PATTERNS.entrySet()) {
            Matcher degreeMatcher = entry.getValue().matcher(fullText);
            if (degreeMatcher.find()) {
                degrees.add(entry.getKey());
                addEvidence(evidence, "Degree (" + entry.getKey() + ")", degreeMatcher.group(), pages, degreeMatcher.start(), pastedText);
            }
        }
        if (degrees.isEmpty()) notes.add("Degree requirement was not recognized. Check the notice and add it if specified.");

        Integer graduationYear = null;
        Matcher yearMatcher = YEAR.matcher(fullText);
        while (yearMatcher.find()) {
            int candidate = Integer.parseInt(yearMatcher.group(1));
            String context = context(fullText, yearMatcher.start(), yearMatcher.end()).toLowerCase(Locale.ROOT);
            if (context.contains("batch") || context.contains("passing") || context.contains("graduat") || context.contains("year of completion")) {
                graduationYear = candidate;
                addEvidence(evidence, "Graduation year", yearMatcher.group(), pages, yearMatcher.start(), pastedText);
                break;
            }
        }
        if (graduationYear == null) notes.add("Graduation year was not confidently identified. Confirm it manually if the notice has a batch restriction.");

        Double minimumPercentage = null;
        Matcher percentageMatcher = PERCENTAGE.matcher(fullText);
        Matcher cgpaMatcher = CGPA.matcher(fullText);
        if (percentageMatcher.find()) {
            String valStr = percentageMatcher.group(1) != null ? percentageMatcher.group(1) : percentageMatcher.group(2);
            minimumPercentage = Double.parseDouble(valStr);
            addEvidence(evidence, "Minimum percentage", percentageMatcher.group(), pages, percentageMatcher.start(), pastedText);
        } else if (cgpaMatcher.find()) {
            String valStr = cgpaMatcher.group(1) != null ? cgpaMatcher.group(1)
                    : (cgpaMatcher.group(2) != null ? cgpaMatcher.group(2) : cgpaMatcher.group(3));
            double cgpaVal = Double.parseDouble(valStr);
            minimumPercentage = cgpaVal;
            addEvidence(evidence, "Minimum CGPA", cgpaMatcher.group(), pages, cgpaMatcher.start(), pastedText);
            notes.add("The notice specifies a " + cgpaVal + " CGPA cutoff.");
        } else if (Pattern.compile("(?i)\\b(?:CGPA|GPA)\\b").matcher(fullText).find()) {
            notes.add("The notice mentions CGPA/GPA. Please confirm the required score and enter it manually.");
        } else {
            notes.add("A minimum percentage or CGPA was not recognized. Check whether the notice includes one.");
        }

        Integer maximumBacklogs = null;
        Matcher zeroBacklog = BACKLOG_ZERO.matcher(fullText);
        Matcher backlogCount = BACKLOG_COUNT.matcher(fullText);
        if (zeroBacklog.find()) {
            maximumBacklogs = 0;
            addEvidence(evidence, "Maximum active backlogs", zeroBacklog.group(), pages, zeroBacklog.start(), pastedText);
        } else if (backlogCount.find()) {
            String countStr = backlogCount.group(1) != null ? backlogCount.group(1) : backlogCount.group(2);
            maximumBacklogs = Integer.parseInt(countStr);
            addEvidence(evidence, "Maximum active backlogs", backlogCount.group(), pages, backlogCount.start(), pastedText);
        } else {
            notes.add("Backlog policy was not recognized. Confirm the rule manually if one is specified.");
        }

        List<String> roleSkills = new ArrayList<>();
        for (String skill : SKILLS) {
            Matcher skillMatcher = Pattern.compile("(?i)\\b" + Pattern.quote(skill) + "\\b").matcher(fullText);
            if (skillMatcher.find()) {
                roleSkills.add(skill);
                addEvidence(evidence, "Role skill", skillMatcher.group(), pages, skillMatcher.start(), pastedText);
            }
        }
        if (roleSkills.isEmpty()) notes.add("No recognized skills were found. You can add role skills after reviewing the notice.");
        notes.add("Extracted details are suggestions. Review and edit every field before relying on the comparison.");

        return new NoticeAnalysis(new NoticeRequirements(role, new ArrayList<>(degrees), graduationYear,
                minimumPercentage, maximumBacklogs, roleSkills, evidence, notes), pages.size(), fullText.length());
    }

    private List<String> extractPages(byte[] bytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            List<String> pages = new ArrayList<>();
            for (int page = 1; page <= document.getNumberOfPages(); page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                pages.add(stripper.getText(document).trim());
            }
            return pages;
        }
    }

    private String findCompany(String text) {
        Matcher matcher = Pattern.compile("(?im)(?:company name|company|organization|employer|hiring organization|client)\\s*[:\\-–]?\\s*([^\\r\\n]{2,60})").matcher(text);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return "";
    }

    private String extractOpportunityTitle(String text) {
        String company = findCompany(text);
        String role = findRole(text);

        if (!company.isBlank() && !role.isBlank()) {
            if (role.toLowerCase(Locale.ROOT).contains(company.toLowerCase(Locale.ROOT))) {
                return role;
            }
            return company + " - " + role;
        }
        if (!role.isBlank()) {
            return role;
        }
        if (!company.isBlank()) {
            return company;
        }
        // Fallback: check first 4 lines for a short descriptive title
        String[] lines = text.split("\\r?\\n");
        for (int i = 0; i < Math.min(lines.length, 4); i++) {
            String candidate = lines[i].trim();
            if (!candidate.isBlank() && candidate.length() >= 3 && candidate.length() <= 50
                    && !candidate.toLowerCase(Locale.ROOT).startsWith("job description")
                    && !candidate.toLowerCase(Locale.ROOT).startsWith("dear student")
                    && !candidate.toLowerCase(Locale.ROOT).startsWith("greetings")) {
                return candidate;
            }
        }
        return "Placement Drive";
    }

    private String findRole(String text) {
        // 1. Explicit Role / Title / Position / Job Profile labels
        Matcher matcher = Pattern.compile("(?im)(?:job title|role|position|designation|job profile|profile)\\s*[:\\-–]?\\s*([^\\r\\n]{2,70})").matcher(text);
        if (matcher.find()) {
            String candidate = matcher.group(1).trim();
            if (!candidate.toLowerCase(Locale.ROOT).startsWith("ctc")) {
                return candidate;
            }
        }
        // 2. Intent patterns: "evaluate candidates for a 6-month internship program" / "hiring for ..."
        Matcher intentMatcher = Pattern.compile("(?im)(?:evaluate candidates for a|hiring for a|looking for a|opportunity for a)\\s+([^\\r\\n,\\.]{3,60}?(?:internship|intern|engineer|developer|analyst|associate|trainee|program))").matcher(text);
        if (intentMatcher.find()) {
            return intentMatcher.group(1).trim();
        }
        // 3. Job Functions / Category
        Matcher functionMatcher = Pattern.compile("(?im)(?:job function[s]?|category)\\s*[:\\-–]?\\s*\\r?\\n?\\s*([A-Za-z\\s]{3,40})").matcher(text);
        if (functionMatcher.find()) {
            String fn = functionMatcher.group(1).trim();
            if (!fn.equalsIgnoreCase("Tier 1")) {
                return fn;
            }
        }
        return "";
    }

    private void addEvidenceIfFound(List<Evidence> evidence, String field, String value, List<String> pages, boolean pastedText) {
        if (value == null || value.isBlank()) return;
        for (int i = 0; i < pages.size(); i++) {
            int index = pages.get(i).toLowerCase(Locale.ROOT).indexOf(value.toLowerCase(Locale.ROOT));
            if (index >= 0) {
                evidence.add(new Evidence(field, pastedText ? 0 : i + 1, excerpt(pages.get(i), index, index + value.length())));
                return;
            }
        }
    }

    private void addEvidence(List<Evidence> evidence, String field, String value, List<String> pages, int fullTextIndex, boolean pastedText) {
        int offset = 0;
        for (int i = 0; i < pages.size(); i++) {
            int end = offset + pages.get(i).length();
            if (fullTextIndex >= offset && fullTextIndex <= end) {
                int localStart = Math.max(0, fullTextIndex - offset);
                evidence.add(new Evidence(field, pastedText ? 0 : i + 1, excerpt(pages.get(i), localStart, localStart + value.length())));
                return;
            }
            offset = end + 1;
        }
    }

    private String excerpt(String text, int start, int end) {
        int left = Math.max(0, start - 65);
        int right = Math.min(text.length(), Math.max(end, start) + 65);
        return (left > 0 ? "…" : "") + text.substring(left, right).replaceAll("\\s+", " ").trim() + (right < text.length() ? "…" : "");
    }

    private String context(String text, int start, int end) {
        return text.substring(Math.max(0, start - 50), Math.min(text.length(), end + 50));
    }

    public record NoticeAnalysis(NoticeRequirements requirements, int pages, int extractedCharacters) {}
}
