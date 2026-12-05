package com.aryan.hirestream.job.repository;

import com.aryan.hirestream.job.entity.JobTag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobTagRepository extends JpaRepository<JobTag, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    boolean existsBySlug(String slug);

    List<JobTag> findAllByOrderByNameAsc();
}
