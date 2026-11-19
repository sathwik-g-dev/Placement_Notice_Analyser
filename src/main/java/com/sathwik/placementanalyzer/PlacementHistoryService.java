package com.sathwik.placementanalyzer;

import com.sathwik.placementanalyzer.entity.EvaluationRecordEntity;
import com.sathwik.placementanalyzer.entity.JobNoticeEntity;
import com.sathwik.placementanalyzer.entity.StudentProfileEntity;
import com.sathwik.placementanalyzer.repository.EvaluationRecordRepository;
import com.sathwik.placementanalyzer.repository.JobNoticeRepository;
import com.sathwik.placementanalyzer.repository.StudentProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class PlacementHistoryService {
    private final StudentProfileRepository studentRepository;
    private final JobNoticeRepository noticeRepository;
    private final EvaluationRecordRepository evaluationRepository;

    public PlacementHistoryService(
            StudentProfileRepository studentRepository,
            JobNoticeRepository noticeRepository,
            EvaluationRecordRepository evaluationRepository) {
        this.studentRepository = studentRepository;
        this.noticeRepository = noticeRepository;
        this.evaluationRepository = evaluationRepository;
    }

    @Transactional
    public EvaluationRecordEntity saveEvaluation(NoticeRequirements requirements, StudentProfile profile, EligibilityResult result) {
        StudentProfileEntity student = studentRepository.findFirstByOrderByIdAsc()
                .orElseGet(() -> {
                    StudentProfileEntity s = new StudentProfileEntity();
                    s.setFullName("Student");
                    s.setEmail("student@campus.edu");
                    return s;
                });
        student.setDegree(profile.degree());
        student.setGraduationYear(profile.graduationYear());
        student.setPercentage(profile.percentage());
        student.setActiveBacklogs(profile.activeBacklogs());
        student.setSkills(profile.skills() != null ? String.join(", ", profile.skills()) : "");
        if (profile.resumeText() != null && !profile.resumeText().isBlank()) {
            student.setResumeText(profile.resumeText());
        }
        student = studentRepository.save(student);

        JobNoticeEntity notice = new JobNoticeEntity();
        String title = (requirements.roleTitle() != null && !requirements.roleTitle().isBlank())
                ? requirements.roleTitle()
                : "Campus Placement Drive";
        notice.setCompanyName(title);
        notice.setRoleTitle(title);
        notice.setEligibleDegrees(String.join(", ", requirements.degrees()));
        notice.setGraduationYear(requirements.graduationYear());
        notice.setMinimumPercentage(requirements.minimumPercentage());
        notice.setMaximumActiveBacklogs(requirements.maximumActiveBacklogs());
        notice.setRoleSkills(String.join(", ", requirements.roleSkills()));
        notice = noticeRepository.save(notice);

        EvaluationRecordEntity record = new EvaluationRecordEntity(
                student,
                notice,
                result.status(),
                result.summary(),
                String.join(", ", result.skillGaps())
        );
        return evaluationRepository.save(record);
    }

    public List<HistoryItem> getHistory() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");
        return evaluationRepository.findAllByOrderByEvaluatedAtDesc().stream()
                .map(record -> new HistoryItem(
                        record.getId(),
                        record.getNotice() != null ? record.getNotice().getRoleTitle() : "Campus Drive",
                        record.getStatus(),
                        record.getSummary(),
                        record.getSkillGaps(),
                        record.getEvaluatedAt() != null ? record.getEvaluatedAt().format(formatter) : "Recently"
                ))
                .toList();
    }

    @Transactional
    public void clearHistory() {
        evaluationRepository.deleteAll();
        noticeRepository.deleteAll();
    }

    public record HistoryItem(
            Long id,
            String roleTitle,
            String status,
            String summary,
            String skillGaps,
            String evaluatedAt
    ) {}
}
