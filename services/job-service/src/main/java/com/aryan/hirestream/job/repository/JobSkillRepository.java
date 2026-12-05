package com.aryan.hirestream.job.repository;

import com.aryan.hirestream.job.entity.JobSkill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobSkillRepository extends JpaRepository<JobSkill, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    boolean existsBySlug(String slug);

    List<JobSkill> findAllByOrderByNameAsc();

    List<JobSkill> findByActiveTrueOrderByNameAsc();

    List<JobSkill> findByActiveTrueAndCategoryOrderByNameAsc(com.aryan.hirestream.common.enums.SkillCategory category);
}
