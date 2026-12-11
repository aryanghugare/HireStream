package com.aryan.hirestream.application.service;

import com.aryan.hirestream.application.client.RemoteLookups;
import com.aryan.hirestream.application.dto.ApplicationRequests.ApplyRequest;
import com.aryan.hirestream.application.dto.ApplicationRequests.WithdrawRequest;
import com.aryan.hirestream.application.dto.ApplicationResponse;
import com.aryan.hirestream.application.entity.Application;
import com.aryan.hirestream.application.repository.ApplicationRepository;
import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.PageResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.enums.ApplicationStatus;
import com.aryan.hirestream.common.enums.JobStatus;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ConflictException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.application.event.StatusEvents;
import com.aryan.hirestream.application.screening.ApplicationSubmitted;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;

/** The candidate's side: apply, list, view, withdraw. */
@Service
@RequiredArgsConstructor
public class ApplicationService {

    static final int MAX_PAGE_SIZE = 50;

    /** A candidate can withdraw only while the application is still in progress. */
    static final Set<ApplicationStatus> WITHDRAWABLE = EnumSet.of(
            ApplicationStatus.PENDING, ApplicationStatus.REVIEWING,
            ApplicationStatus.SHORTLISTED, ApplicationStatus.INTERVIEW_SCHEDULED);

    private final ApplicationRepository repository;
    private final RemoteLookups remote;
    private final Clock clock;
    private final ApplicationEventPublisher events;
    private final SubmittedResumes submittedResumes;

    /**
     * Checks done here that the reference skipped: the job must be OPEN and its deadline not
     * passed, and the resume must belong to the candidate.
     */
    @Transactional
    public ApplicationResponse apply(Long candidateId, String candidateEmail, ApplyRequest req) {
        // One application per job, for good: a withdrawn application cannot be sent again. (Allowing
        // it would let a candidate apply/withdraw in a loop, each time emailing the employer and
        // spending an AI screening.)
        repository.findByCandidateIdAndJobId(candidateId, req.jobId()).ifPresent(existing -> {
            throw new ConflictException(existing.getStatus() == ApplicationStatus.WITHDRAWN
                    ? "You withdrew your application to this job; it cannot be submitted again"
                    : "You have already applied to this job");
        });
        JobResponse job = remote.job(req.jobId());
        if (job.status() != JobStatus.OPEN || !job.companyAllowed()) {   // closed job, or suspended company
            throw new BadRequestException("This job is not accepting applications");
        }
        if (job.applicationDeadline() != null && job.applicationDeadline().isBefore(LocalDate.now(clock))) {
            throw new BadRequestException("The application deadline for this job has passed");
        }
        ResumeResponse resume = remote.resumeOf(candidateId, req.resumeId());

        Application a = new Application();
        a.setCandidateId(candidateId);
        a.setJobId(job.id());
        a.setCompanyId(job.companyId());
        a.setEmployerId(job.employerId());
        a.setJobTitle(job.title());
        a.setCompanyName(job.companyName());
        a.setResumeId(resume.id());
        a.setResumeSnapshot(submittedResumes.snapshot(resume));
        a.setCandidateEmail(candidateEmail);
        a.setCandidateName(remote.fullName(candidateId).orElseGet(() -> nameFrom(resume, candidateEmail)));
        a.setCoverLetter(req.coverLetter());
        a.setExpectedSalary(req.expectedSalary());
        a.setAvailableFrom(req.availableFrom());
        a.setStatus(ApplicationStatus.PENDING);
        a.setStatusChangedAt(Instant.now(clock));
        try {
            Application saved = repository.saveAndFlush(a);
            events.publishEvent(new ApplicationSubmitted(saved.getId()));   // AI screening runs after commit, in the background
            return ApplicationMapper.toResponse(saved);
        } catch (DataIntegrityViolationException e) {
            // two requests at the same moment: the unique (candidateId, jobId) constraint decides
            throw new ConflictException("You have already applied to this job");
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<ApplicationResponse> mine(Long candidateId, ApplicationStatus status, int page, int size) {
        PageRequest pr = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "appliedAt"));
        Page<Application> result = status == null
                ? repository.findByCandidateId(candidateId, pr)
                : repository.findByCandidateIdAndStatus(candidateId, status, pr);
        return PageResponse.from(result, ApplicationMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public ApplicationResponse getAsCandidate(Long candidateId, Long applicationId) {
        return ApplicationMapper.toResponse(ownedByCandidate(candidateId, applicationId));
    }

    @Transactional
    public ApplicationResponse withdraw(Long candidateId, Long applicationId, WithdrawRequest req) {
        Application a = ownedByCandidate(candidateId, applicationId);
        if (!WITHDRAWABLE.contains(a.getStatus())) {
            throw new BadRequestException("An application that is " + a.getStatus() + " cannot be withdrawn");
        }
        Instant now = Instant.now(clock);
        ApplicationStatus from = a.getStatus();
        a.setStatus(ApplicationStatus.WITHDRAWN);
        a.setStatusChangedAt(now);
        a.setWithdrawnAt(now);
        a.setWithdrawnReason(req == null ? null : req.reason());
        Application saved = repository.save(a);
        events.publishEvent(StatusEvents.of(saved, from, null));   // sent to Kafka after commit
        return ApplicationMapper.toResponse(saved);
    }

    /** 404 for someone else's application (the reference let anyone read any application by id). */
    Application ownedByCandidate(Long candidateId, Long applicationId) {
        return repository.findById(applicationId)
                .filter(a -> a.getCandidateId().equals(candidateId))
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id " + applicationId));
    }

    private static String nameFrom(ResumeResponse resume, String email) {
        var p = resume.personalInfo();
        String name = p == null ? "" : ((p.firstName() == null ? "" : p.firstName()) + " "
                + (p.lastName() == null ? "" : p.lastName())).trim();
        return name.isEmpty() ? email.substring(0, email.indexOf('@')) : name;
    }
}
