package com.sathwik.placementanalyzer.repository;

import com.sathwik.placementanalyzer.entity.StudentProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StudentProfileRepository extends JpaRepository<StudentProfileEntity, Long> {
    Optional<StudentProfileEntity> findByEmail(String email);
    Optional<StudentProfileEntity> findFirstByOrderByIdAsc();
}
