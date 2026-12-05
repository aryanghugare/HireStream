package com.aryan.hirestream.job.repository;

import com.aryan.hirestream.common.enums.JobStatus;
import com.aryan.hirestream.job.entity.Job;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface JobRepository extends JpaRepository<Job, Long> {

    /** Employer's own jobs, optionally filtered by status. */
    @Query("select j from Job j where j.employerId = :employerId and (:status is null or j.status = :status)")
    Page<Job> findMine(Long employerId, JobStatus status, Pageable pageable);
}
