package com.aryan.hirestream.resume.repository;

import com.aryan.hirestream.resume.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {

    List<Resume> findByCandidateIdAndActiveTrueOrderByIsDefaultDescUpdatedAtDesc(Long candidateId);

    long countByCandidateIdAndActiveTrue(Long candidateId);

    Optional<Resume> findByCandidateIdAndActiveTrueAndIsDefaultTrue(Long candidateId);

    Optional<Resume> findByIdAndActiveTrue(Long id);

    Optional<Resume> findByShareTokenAndActiveTrue(String shareToken);
}
