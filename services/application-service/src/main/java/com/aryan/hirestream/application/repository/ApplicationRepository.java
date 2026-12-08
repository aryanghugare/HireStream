package com.aryan.hirestream.application.repository;

import com.aryan.hirestream.application.entity.Application;
import com.aryan.hirestream.common.enums.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ApplicationRepository extends JpaRepository<Application, Long>, JpaSpecificationExecutor<Application> {

    boolean existsByCandidateIdAndJobId(Long candidateId, Long jobId);

    Page<Application> findByCandidateId(Long candidateId, Pageable pageable);

    Page<Application> findByCandidateIdAndStatus(Long candidateId, ApplicationStatus status, Pageable pageable);
}
