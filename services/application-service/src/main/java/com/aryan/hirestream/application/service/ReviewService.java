package com.aryan.hirestream.application.service;

import com.aryan.hirestream.application.client.RemoteLookups;
import com.aryan.hirestream.application.dto.ApplicationResponse;
import com.aryan.hirestream.application.dto.ReviewRequests.NoteRequest;
import com.aryan.hirestream.application.dto.ReviewRequests.NoteResponse;
import com.aryan.hirestream.application.dto.ReviewRequests.StatusChangeRequest;
import com.aryan.hirestream.application.entity.Application;
import com.aryan.hirestream.application.entity.ApplicationNote;
import com.aryan.hirestream.application.repository.ApplicationNoteRepository;
import com.aryan.hirestream.application.repository.ApplicationRepository;
import com.aryan.hirestream.application.repository.ApplicationSpecifications;
import com.aryan.hirestream.common.dto.PageResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.enums.AiShortlistStatus;
import com.aryan.hirestream.common.enums.ApplicationStatus;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.application.event.StatusEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.aryan.hirestream.common.enums.ApplicationStatus.*;

/** The employer's side: review applications to their own jobs. */
@Service
@RequiredArgsConstructor
public class ReviewService {

    static final int MAX_NOTES = 100;

    /**
     * Allowed status changes by the employer. The reference allowed any change, including
     * setting WITHDRAWN (only the candidate may do that) or reopening a HIRED application.
     */
    static final Map<ApplicationStatus, Set<ApplicationStatus>> TRANSITIONS = new EnumMap<>(Map.of(
            PENDING, EnumSet.of(REVIEWING, SHORTLISTED, REJECTED),
            REVIEWING, EnumSet.of(SHORTLISTED, REJECTED),
            SHORTLISTED, EnumSet.of(INTERVIEW_SCHEDULED, REJECTED),
            INTERVIEW_SCHEDULED, EnumSet.of(HIRED, REJECTED),
            REJECTED, EnumSet.noneOf(ApplicationStatus.class),
            HIRED, EnumSet.noneOf(ApplicationStatus.class),
            WITHDRAWN, EnumSet.noneOf(ApplicationStatus.class)));

    private final ApplicationRepository repository;
    private final ApplicationNoteRepository noteRepository;
    private final RemoteLookups remote;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    /** NEWEST = latest applications first; AI_SCORE = best AI match first (unscreened last). */
    public enum ReceivedSort { NEWEST, AI_SCORE }

    @Transactional(readOnly = true)
    public PageResponse<ApplicationResponse> received(Long employerId, Long jobId, ApplicationStatus status,
                                                      Boolean starred, AiShortlistStatus aiStatus, ReceivedSort sort,
                                                      int page, int size) {
        Sort order = sort == ReceivedSort.AI_SCORE
                ? Sort.by(Sort.Order.desc("aiScore").nullsLast(), Sort.Order.desc("appliedAt"))
                : Sort.by(Sort.Direction.DESC, "appliedAt");
        PageRequest pr = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, ApplicationService.MAX_PAGE_SIZE), order);
        return PageResponse.from(
                repository.findAll(ApplicationSpecifications.receivedBy(employerId, jobId, status, starred, aiStatus), pr),
                ApplicationMapper::toEmployerResponse);
    }

    @Transactional(readOnly = true)
    public ApplicationResponse get(Long employerId, Long applicationId) {
        return ApplicationMapper.toEmployerResponse(ownedByEmployer(employerId, applicationId));
    }

    @Transactional
    public ApplicationResponse changeStatus(Long employerId, Long applicationId, StatusChangeRequest req) {
        Application a = ownedByEmployer(employerId, applicationId);
        ApplicationStatus from = a.getStatus();
        if (!TRANSITIONS.get(from).contains(req.status())) {
            throw new BadRequestException("Cannot change status from " + from + " to " + req.status()
                    + (TRANSITIONS.get(from).isEmpty() ? " (" + from + " is final)" : "; allowed: " + TRANSITIONS.get(from)));
        }
        a.setStatus(req.status());
        a.setStatusChangedAt(Instant.now(clock));
        a.setStatusMessage(req.message() == null || req.message().isBlank() ? null : req.message().trim());
        Application saved = repository.save(a);
        events.publishEvent(StatusEvents.of(saved, from, saved.getStatusMessage()));   // sent to Kafka after commit
        return ApplicationMapper.toEmployerResponse(saved);
    }

    @Transactional
    public ApplicationResponse toggleStar(Long employerId, Long applicationId) {
        Application a = ownedByEmployer(employerId, applicationId);
        a.setStarred(!a.isStarred());
        return ApplicationMapper.toEmployerResponse(repository.save(a));
    }

    /**
     * The resume attached to the application, even if it is PRIVATE: applying shares it with this employer.
     * Read through resume-service's /internal API (the reference called the public API with a forged X-User-Id).
     */
    @Transactional(readOnly = true)
    public ResumeResponse resume(Long employerId, Long applicationId) {
        Application a = ownedByEmployer(employerId, applicationId);
        return remote.resumeOf(a.getCandidateId(), a.getResumeId());
    }

    @Transactional
    public NoteResponse addNote(Long employerId, Long applicationId, NoteRequest req) {
        Application a = ownedByEmployer(employerId, applicationId);
        if (noteRepository.countByApplication_Id(applicationId) >= MAX_NOTES) {
            throw new BadRequestException("An application can have at most " + MAX_NOTES + " notes");
        }
        ApplicationNote n = new ApplicationNote();
        n.setApplication(a);
        n.setAuthorId(employerId);
        n.setContent(req.content().trim());
        return toNote(noteRepository.save(n));
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> notes(Long employerId, Long applicationId) {
        ownedByEmployer(employerId, applicationId);
        return noteRepository.findByApplication_IdOrderByCreatedAtDesc(applicationId).stream().map(ReviewService::toNote).toList();
    }

    /** 404 unless the application is to one of this employer's jobs. */
    public Application ownedByEmployer(Long employerId, Long applicationId) {
        return repository.findById(applicationId)
                .filter(a -> a.getEmployerId().equals(employerId))
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id " + applicationId));
    }

    private static NoteResponse toNote(ApplicationNote n) {
        return new NoteResponse(n.getId(), n.getAuthorId(), n.getContent(), n.getCreatedAt());
    }
}
