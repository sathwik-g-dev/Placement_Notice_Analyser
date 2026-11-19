package com.sathwik.placementanalyzer.repository;

import com.sathwik.placementanalyzer.entity.EvaluationRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EvaluationRecordRepository extends JpaRepository<EvaluationRecordEntity, Long> {
    List<EvaluationRecordEntity> findByStudentIdOrderByEvaluatedAtDesc(Long studentId);
    List<EvaluationRecordEntity> findAllByOrderByEvaluatedAtDesc();
}
