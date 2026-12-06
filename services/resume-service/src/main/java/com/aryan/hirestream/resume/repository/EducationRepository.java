package com.aryan.hirestream.resume.repository;

import com.aryan.hirestream.resume.entity.Education;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EducationRepository extends JpaRepository<Education, Long> {

    List<Education> findByResume_IdOrderByDisplayOrderAscStartDateDesc(Long resumeId);

    Optional<Education> findByIdAndResume_Id(Long id, Long resumeId);

    long countByResume_Id(Long resumeId);
}
