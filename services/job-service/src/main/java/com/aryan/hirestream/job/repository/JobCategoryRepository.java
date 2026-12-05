package com.aryan.hirestream.job.repository;

import com.aryan.hirestream.job.entity.JobCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobCategoryRepository extends JpaRepository<JobCategory, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    boolean existsBySlug(String slug);

    List<JobCategory> findAllByOrderByNameAsc();

    List<JobCategory> findByActiveTrueOrderByNameAsc();
}
