package com.aryan.hirestream.resume.repository;

import com.aryan.hirestream.resume.entity.ResumeSkill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeSkillRepository extends JpaRepository<ResumeSkill, Long> {

    List<ResumeSkill> findByResume_IdOrderByIdAsc(Long resumeId);

    Optional<ResumeSkill> findByIdAndResume_Id(Long id, Long resumeId);

    long countByResume_Id(Long resumeId);

    boolean existsByResume_IdAndNameIgnoreCaseAndIdNot(Long resumeId, String name, Long id);
}
