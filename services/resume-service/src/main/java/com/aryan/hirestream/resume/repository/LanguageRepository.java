package com.aryan.hirestream.resume.repository;

import com.aryan.hirestream.resume.entity.Language;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LanguageRepository extends JpaRepository<Language, Long> {

    List<Language> findByResume_IdOrderByIdAsc(Long resumeId);

    Optional<Language> findByIdAndResume_Id(Long id, Long resumeId);

    long countByResume_Id(Long resumeId);

    boolean existsByResume_IdAndNameIgnoreCaseAndIdNot(Long resumeId, String name, Long id);
}
