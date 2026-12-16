package com.sathwik.placementanalyzer;

import com.sathwik.placementanalyzer.entity.StudentProfileEntity;
import com.sathwik.placementanalyzer.repository.StudentProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ApiController {
    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
    private final NoticeAnalysisService analysisService;
    private final EligibilityService eligibilityService;
    private final PlacementHistoryService historyService;
    private final ResumeAnalysisService resumeService;
    private final StudentProfileRepository studentRepository;

    public ApiController(NoticeAnalysisService analysisService,
                         EligibilityService eligibilityService,
                         PlacementHistoryService historyService,
                         ResumeAnalysisService resumeService,
                         StudentProfileRepository studentRepository) {
        this.analysisService = analysisService;
        this.eligibilityService = eligibilityService;
        this.historyService = historyService;
        this.resumeService = resumeService;
        this.studentRepository = studentRepository;
    }

    @PostMapping(value = "/notices/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public NoticeAnalysisService.NoticeAnalysis analyze(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a PDF notice first.");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "The PDF must be 5 MB or smaller.");
        }
        String name = file.getOriginalFilename() == null ? "notice.pdf" : file.getOriginalFilename();
        if (!name.toLowerCase().endsWith(".pdf")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please upload a PDF file.");
        }
        try {
            return analysisService.analyze(file.getBytes());
        } catch (IOException | IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "I couldn't read this PDF. Try a text-based PDF or enter the requirements manually.", exception);
        }
    }

    @PostMapping(value = "/notices/analyze-text", consumes = MediaType.APPLICATION_JSON_VALUE)
    public NoticeAnalysisService.NoticeAnalysis analyzeText(@RequestBody TextNoticeRequest request) {
        if (request.text() == null || request.text().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Paste the job details first.");
        }
        if (request.text().length() > 20000) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Keep pasted job details under 20,000 characters.");
        }
        return analysisService.analyzeText(request.text());
    }

    @GetMapping("/resume/current")
    public ResponseEntity<ResumeStatus> getSavedResume() {
        return studentRepository.findFirstByOrderByIdAsc()
                .filter(s -> s.getResumeFileName() != null && s.getResumeText() != null && !s.getResumeText().isBlank())
                .map(s -> ResponseEntity.ok(new ResumeStatus(s.getResumeFileName(), true)))
                .orElseGet(() -> ResponseEntity.ok(new ResumeStatus("", false)));
    }

    @PostMapping(value = "/resume/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResumeAnalysisService.ParsedResume uploadResume(@RequestParam("resume") MultipartFile file) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a PDF resume first.");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Resume PDF must be 5 MB or smaller.");
        }
        String name = file.getOriginalFilename() == null ? "resume.pdf" : file.getOriginalFilename();
        if (!name.toLowerCase().endsWith(".pdf")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please upload a PDF file.");
        }
        try {
            ResumeAnalysisService.ParsedResume parsed = resumeService.parseResume(file.getBytes(), name);
            StudentProfileEntity student = studentRepository.findFirstByOrderByIdAsc()
                    .orElseGet(() -> {
                        StudentProfileEntity s = new StudentProfileEntity();
                        s.setEmail("student@campus.edu");
                        return s;
                    });
            if (!parsed.fullName().isBlank()) student.setFullName(parsed.fullName());
            if (!parsed.email().isBlank()) student.setEmail(parsed.email());
            if (!parsed.degree().isBlank()) student.setDegree(parsed.degree());
            if (parsed.graduationYear() != null) student.setGraduationYear(parsed.graduationYear());
            // Intentionally do NOT auto-populate student.setPercentage(parsed.score()) from the resume parse
            // to avoid ambiguity or incorrect historical scores (e.g. past BCA vs current MCA scores).
            if (!parsed.skills().isEmpty()) student.setSkills(String.join(", ", parsed.skills()));
            student.setResumeText(parsed.rawText());
            student.setResumeFileName(name);
            studentRepository.save(student);
            return parsed;
        } catch (IOException | IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not extract text from this resume PDF. Ensure it contains selectable text.", ex);
        }
    }

    @PostMapping("/evaluate")
    public EligibilityResult evaluate(@RequestBody EvaluationRequest request) {
        StudentProfile profile = request.profile();
        if (profile.resumeText() == null || profile.resumeText().isBlank()) {
            var saved = studentRepository.findFirstByOrderByIdAsc();
            if (saved.isPresent() && saved.get().getResumeText() != null) {
                profile = new StudentProfile(
                        profile.degree(),
                        profile.graduationYear(),
                        profile.percentage(),
                        profile.activeBacklogs(),
                        profile.skills(),
                        saved.get().getResumeText()
                );
            }
        }
        EligibilityResult result = eligibilityService.evaluate(request.requirements(), profile);
        try {
            historyService.saveEvaluation(request.requirements(), profile, result);
        } catch (Exception ex) {
            System.err.println("Warning: failed to persist evaluation history: " + ex.getMessage());
            ex.printStackTrace();
        }
        return result;
    }

    @GetMapping("/history")
    public List<PlacementHistoryService.HistoryItem> getHistory() {
        return historyService.getHistory();
    }

    @DeleteMapping("/history")
    public ResponseEntity<Void> clearHistory() {
        historyService.clearHistory();
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> handle(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode())
                .body(new ApiError(exception.getReason() == null ? "Something went wrong." : exception.getReason()));
    }

    public record ApiError(String message) {}
    public record TextNoticeRequest(String text) {}
    public record EvaluationRequest(NoticeRequirements requirements, StudentProfile profile) {}
    public record ResumeStatus(String fileName, boolean hasResume) {}
}
