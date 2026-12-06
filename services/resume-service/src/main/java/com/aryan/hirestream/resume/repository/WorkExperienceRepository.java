package com.aryan.hirestream.resume.repository;

import com.aryan.hirestream.resume.entity.WorkExperience;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkExperienceRepository extends JpaRepository<WorkExperience, Long> {

    List<WorkExperience> findByResume_IdOrderByDisplayOrderAscStartDateDesc(Long resumeId);

    Optional<WorkExperience> findByIdAndResume_Id(Long id, Long resumeId);

    long countByResume_Id(Long resumeId);
}
