package com.sathwik.placementanalyzer;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ResumeAnalysisService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("(?i)\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b");
    private static final Pattern YEAR_PATTERN = Pattern.compile("\\b(202[0-9])\\b");
    private static final Pattern CGPA_PATTERN = Pattern.compile("(?i)(?:(?:CGPA|GPA|Aggregate)\\s*[:=\\-]\\s*|CGPA\\s+of\\s+|\\b)(\\d{1,2}(?:\\.\\d{1,2})?)\\s*(?:\\/\\s*10|\\b)");
    private static final Pattern PERCENT_PATTERN = Pattern.compile("(?i)(?:(?:percentage|aggregate|marks?)\\s*[:=\\-]?\\s*|\\b)(\\d{1,2}(?:\\.\\d{1,2})?)\\s*%");

    private static final Map<String, Pattern> DEGREE_PATTERNS = new LinkedHashMap<>();
    static {
        DEGREE_PATTERNS.put("MCA", Pattern.compile("(?i)\\b(?:M\\.?\\s*C\\.?\\s*A\\.?|Master\\s+of\\s+Computer\\s+Applications?|MCA)\\b"));
        DEGREE_PATTERNS.put("B.Tech", Pattern.compile("(?i)\\b(?:B\\.?\\s*Tech(?:nology)?|BTech)\\b"));
        DEGREE_PATTERNS.put("B.E.", Pattern.compile("(?i)\\b(?:B\\.?\\s*E\\.?|Bachelor\\s+of\\s+Engineering|BE)\\b"));
        DEGREE_PATTERNS.put("M.Tech", Pattern.compile("(?i)\\b(?:M\\.?\\s*Tech(?:nology)?|MTech)\\b"));
        DEGREE_PATTERNS.put("BCA", Pattern.compile("(?i)\\b(?:B\\.?\\s*C\\.?\\s*A\\.?|Bachelor\\s+of\\s+Computer\\s+Applications?|BCA)\\b"));
        DEGREE_PATTERNS.put("MS", Pattern.compile("(?i)\\b(?:M\\.?\\s*S\\.?|Master\\s+of\\s+Science|MS)\\b"));
        DEGREE_PATTERNS.put("M.Sc", Pattern.compile("(?i)\\b(?:M\\.?\\s*Sc\\.?|MSc)\\b"));
        DEGREE_PATTERNS.put("B.Sc", Pattern.compile("(?i)\\b(?:B\\.?\\s*Sc\\.?|BSc)\\b"));
        DEGREE_PATTERNS.put("MBA", Pattern.compile("(?i)\\b(?:M\\.?\\s*B\\.?\\s*A\\.?|MBA)\\b"));
    }

    private static final List<String> TECH_SKILLS = List.of(
            "Python", "Java", "C++", "C#", "C", "JavaScript", "TypeScript", "SQL", "HTML", "CSS",
            "PyTorch", "TensorFlow", "Keras", "NumPy", "Pandas", "Scikit-learn",
            "Machine Learning", "Deep Learning", "Neural Networks", "Computer Vision", "NLP",
            "Spring Boot", "React", "Angular", "Node.js", "Express", "REST API", "GraphQL",
            "MySQL", "PostgreSQL", "MongoDB", "Redis",
            "Git", "Docker", "Kubernetes", "AWS", "Azure", "GCP", "Linux",
            "Data Structures", "Algorithms", "OOP"
    );

    public ParsedResume parseResume(byte[] pdfBytes, String fileName) throws IOException {
        String fullText;
        try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            fullText = stripper.getText(doc).trim();
        }

        if (fullText.isBlank()) {
            throw new IllegalArgumentException("The uploaded resume PDF contains no selectable text.");
        }

        // 1. Email
        String email = "";
        Matcher emailMatcher = EMAIL_PATTERN.matcher(fullText);
        if (emailMatcher.find()) {
            email = emailMatcher.group().toLowerCase(Locale.ROOT);
        }

        // 2. Full Name (heuristically from the first 2-3 lines before email)
        String fullName = extractName(fullText);

        // 3. Degree
        String detectedDegree = "";
        for (var entry : DEGREE_PATTERNS.entrySet()) {
            if (entry.getValue().matcher(fullText).find()) {
                detectedDegree = entry.getKey();
                break;
            }
        }

        // 4. Graduation Year
        Integer gradYear = null;
        Matcher yearMatcher = YEAR_PATTERN.matcher(fullText);
        while (yearMatcher.find()) {
            int yr = Integer.parseInt(yearMatcher.group(1));
            if (yr >= 2023 && yr <= 2028) {
                gradYear = yr;
            }
        }

        // 5. Score: CGPA or Percentage
        Double score = null;
        Matcher cgpaMatcher = CGPA_PATTERN.matcher(fullText);
        if (cgpaMatcher.find()) {
            try {
                double val = Double.parseDouble(cgpaMatcher.group(1));
                if (val >= 4.0 && val <= 10.0) {
                    score = val;
                }
            } catch (Exception ignored) {}
        }
        if (score == null) {
            Matcher pctMatcher = PERCENT_PATTERN.matcher(fullText);
            if (pctMatcher.find()) {
                try {
                    double val = Double.parseDouble(pctMatcher.group(1));
                    if (val >= 40.0 && val <= 100.0) {
                        score = val;
                    }
                } catch (Exception ignored) {}
            }
        }

        // 6. Skills extracted from resume text
        Set<String> matchedSkills = new LinkedHashSet<>();
        for (String skill : TECH_SKILLS) {
            Pattern p = Pattern.compile("(?i)\\b" + Pattern.quote(skill) + "\\b");
            if (p.matcher(fullText).find()) {
                matchedSkills.add(skill);
            }
        }

        return new ParsedResume(
                fullName,
                email,
                detectedDegree,
                gradYear,
                score,
                new ArrayList<>(matchedSkills),
                fullText,
                fileName
        );
    }

    private String extractName(String text) {
        String[] lines = text.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.length() >= 3 && trimmed.length() <= 35 && trimmed.matches("^[A-Za-z\\s.'-]+$")) {
                if (!trimmed.equalsIgnoreCase("Resume") && !trimmed.equalsIgnoreCase("Curriculum Vitae") && !trimmed.equalsIgnoreCase("CV")) {
                    return trimmed;
                }
            }
        }
        return "Student";
    }

    public record ParsedResume(
            String fullName,
            String email,
            String degree,
            Integer graduationYear,
            Double score,
            List<String> skills,
            String rawText,
            String fileName
    ) {}
}
