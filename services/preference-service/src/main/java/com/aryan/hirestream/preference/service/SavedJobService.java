package com.aryan.hirestream.preference.service;

import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.PageResponse;
import com.aryan.hirestream.common.enums.JobStatus;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ConflictException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.preference.client.JobLookup;
import com.aryan.hirestream.preference.dto.SavedJobResponse;
import com.aryan.hirestream.preference.entity.SavedJob;
import com.aryan.hirestream.preference.repository.SavedJobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Save, list and remove a candidate's saved jobs. */
@Service
@RequiredArgsConstructor
public class SavedJobService {

    static final int MAX_SAVED = 200;
    static final int MAX_PAGE_SIZE = 50;

    private final SavedJobRepository repository;
    private final JobLookup jobs;
    private final Clock clock;

    /**
     * Only open jobs can be saved. Unlike the reference, the job is checked to exist, and a
     * draft/closed job gives the same 404 as a missing one (so draft ids don't leak).
     */
    @Transactional
    public SavedJobResponse save(Long candidateId, Long jobId) {
        if (repository.existsByCandidateIdAndJobId(candidateId, jobId)) {
            throw new ConflictException("You have already saved this job");
        }
        if (repository.countByCandidateId(candidateId) >= MAX_SAVED) {
            throw new BadRequestException("You can save at most " + MAX_SAVED + " jobs; remove some first");
        }
        JobResponse job = jobs.job(jobId);
        if (job.status() != JobStatus.OPEN || !job.companyAllowed()) {
            throw new ResourceNotFoundException("Job not found with id " + jobId);
        }
        if (deadlinePassed(job)) {
            throw new BadRequestException("The application deadline for this job has passed");
        }

        SavedJob s = new SavedJob();
        s.setCandidateId(candidateId);
        s.setJobId(job.id());
        s.setJobTitle(job.title());
        s.setCompanyName(job.companyName());
        try {
            s = repository.saveAndFlush(s);
        } catch (DataIntegrityViolationException e) {
            // two "save" clicks at the same moment: the unique (candidateId, jobId) constraint catches it
            throw new ConflictException("You have already saved this job");
        }
        return toResponse(s, Optional.of(Map.of(job.id(), job)));
    }

    /** Newest first, with live job details from ONE batch call to job-service. */
    @Transactional(readOnly = true)
    public PageResponse<SavedJobResponse> mine(Long candidateId, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "savedAt"));
        Page<SavedJob> saved = repository.findByCandidateId(candidateId, pageable);
        Optional<Map<Long, JobResponse>> live = jobs.byIds(saved.getContent().stream().map(SavedJob::getJobId).toList());
        return PageResponse.from(saved, s -> toResponse(s, live));
    }

    @Transactional(readOnly = true)
    public List<Long> savedJobIds(Long candidateId) {
        return repository.findJobIdsByCandidateId(candidateId);
    }

    @Transactional
    public void unsave(Long candidateId, Long jobId) {
        SavedJob s = repository.findByCandidateIdAndJobId(candidateId, jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job " + jobId + " is not in your saved jobs"));
        repository.delete(s);
    }

    private SavedJobResponse toResponse(SavedJob s, Optional<Map<Long, JobResponse>> live) {
        JobResponse job = live.map(m -> m.get(s.getJobId())).orElse(null);
        Boolean available = live.isEmpty() ? null
                : job != null && job.status() == JobStatus.OPEN && job.companyAllowed() && !deadlinePassed(job);
        return new SavedJobResponse(s.getId(), s.getJobId(),
                job != null ? job.title() : s.getJobTitle(),
                job != null && job.companyName() != null ? job.companyName() : s.getCompanyName(),
                s.getSavedAt(), available, job);
    }

    private boolean deadlinePassed(JobResponse job) {
        return job.applicationDeadline() != null && job.applicationDeadline().isBefore(LocalDate.now(clock));
    }
}
