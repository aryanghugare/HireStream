package com.aryan.hirestream.preference.repository;

import com.aryan.hirestream.preference.entity.SavedJob;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SavedJobRepository extends JpaRepository<SavedJob, Long> {

    Page<SavedJob> findByCandidateId(Long candidateId, Pageable pageable);

    boolean existsByCandidateIdAndJobId(Long candidateId, Long jobId);

    Optional<SavedJob> findByCandidateIdAndJobId(Long candidateId, Long jobId);

    long countByCandidateId(Long candidateId);

    /** Just the ids, so the job list page can mark saved jobs with one small call. */
    @Query("select s.jobId from SavedJob s where s.candidateId = :candidateId order by s.savedAt desc")
    List<Long> findJobIdsByCandidateId(Long candidateId);
}
