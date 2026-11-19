package com.sathwik.placementanalyzer.repository;

import com.sathwik.placementanalyzer.entity.JobNoticeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JobNoticeRepository extends JpaRepository<JobNoticeEntity, Long> {
    List<JobNoticeEntity> findAllByOrderByCreatedAtDesc();
}
