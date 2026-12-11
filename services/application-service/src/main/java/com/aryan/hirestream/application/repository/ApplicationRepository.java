package com.aryan.hirestream.application.repository;

import com.aryan.hirestream.application.entity.Application;
import com.aryan.hirestream.common.enums.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long>, JpaSpecificationExecutor<Application> {

    Optional<Application> findByCandidateIdAndJobId(Long candidateId, Long jobId);

    Page<Application> findByCandidateId(Long candidateId, Pageable pageable);

    Page<Application> findByCandidateIdAndStatus(Long candidateId, ApplicationStatus status, Pageable pageable);

    /**
     * Applications still waiting for an AI screening: not screened, still in progress, not given up
     * on, and old enough that the automatic run after applying has had its chance. Fewest failed
     * attempts first, so one application that keeps failing cannot hold up the others.
     */
    @Query("""
            select a.id from Application a
            where a.aiShortlistStatus = com.aryan.hirestream.common.enums.AiShortlistStatus.NOT_SCREENED
              and a.status in :inProgress
              and a.aiScreeningAttempts < :maxAttempts
              and a.appliedAt < :appliedBefore
            order by a.aiScreeningAttempts asc, a.appliedAt asc
            """)
    List<Long> findScreeningBacklog(Collection<ApplicationStatus> inProgress, int maxAttempts, Instant appliedBefore,
                                    Pageable pageable);

    @Modifying
    @Query("update Application a set a.aiScreeningAttempts = a.aiScreeningAttempts + 1 where a.id = :id")
    void countFailedScreening(Long id);
}
