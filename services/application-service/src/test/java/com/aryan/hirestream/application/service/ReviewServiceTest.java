package com.aryan.hirestream.application.service;

import com.aryan.hirestream.application.client.RemoteLookups;
import com.aryan.hirestream.application.dto.ReviewRequests.NoteRequest;
import com.aryan.hirestream.application.dto.ReviewRequests.StatusChangeRequest;
import com.aryan.hirestream.application.entity.Application;
import com.aryan.hirestream.application.repository.ApplicationNoteRepository;
import com.aryan.hirestream.application.repository.ApplicationRepository;
import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.enums.ApplicationStatus;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.common.event.ApplicationStatusChangedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import static com.aryan.hirestream.common.enums.ApplicationStatus.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReviewServiceTest {

    private static final Long EMPLOYER = 2L;

    private ApplicationRepository repo;
    private ApplicationNoteRepository noteRepo;
    private RemoteLookups remote;
    private ApplicationEventPublisher events;
    private ReviewService service;

    @BeforeEach
    void setUp() {
        repo = mock(ApplicationRepository.class);
        noteRepo = mock(ApplicationNoteRepository.class);
        remote = mock(RemoteLookups.class);
        events = mock(ApplicationEventPublisher.class);
        service = new ReviewService(repo, noteRepo, Clock.systemUTC(), events,
                new SubmittedResumes(JsonMapper.builder().build(), remote));
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(noteRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private Application app(Long employer, ApplicationStatus status) {
        Application a = new Application();
        a.setId(1L);
        a.setEmployerId(employer);
        a.setCandidateId(7L);
        a.setResumeId(3L);
        a.setStatus(status);
        when(repo.findById(1L)).thenReturn(Optional.of(a));
        return a;
    }

    @Test
    void followsTheHiringPipeline() {
        app(EMPLOYER, PENDING);
        for (ApplicationStatus next : new ApplicationStatus[]{REVIEWING, SHORTLISTED, INTERVIEW_SCHEDULED, HIRED}) {
            assertThat(service.changeStatus(EMPLOYER, 1L, new StatusChangeRequest(next, null)).status()).isEqualTo(next);
        }
    }

    @Test
    void finalStatesCannotChange() {
        app(EMPLOYER, HIRED);
        assertThatThrownBy(() -> service.changeStatus(EMPLOYER, 1L, new StatusChangeRequest(REJECTED, null)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("final");
        app(EMPLOYER, WITHDRAWN);
        assertThatThrownBy(() -> service.changeStatus(EMPLOYER, 1L, new StatusChangeRequest(REVIEWING, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void employerCannotWithdrawOrSkipToHired() {
        app(EMPLOYER, PENDING);
        assertThatThrownBy(() -> service.changeStatus(EMPLOYER, 1L, new StatusChangeRequest(WITHDRAWN, null)))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.changeStatus(EMPLOYER, 1L, new StatusChangeRequest(HIRED, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void messageIsKeptForTheCandidate() {
        Application a = app(EMPLOYER, PENDING);
        service.changeStatus(EMPLOYER, 1L, new StatusChangeRequest(SHORTLISTED, "  Great profile!  "));
        assertThat(a.getStatusMessage()).isEqualTo("Great profile!");
        assertThat(a.getStatusChangedAt()).isNotNull();

        var captor = ArgumentCaptor.forClass(ApplicationStatusChangedEvent.class);
        verify(events).publishEvent(captor.capture());
        var e = captor.getValue();
        assertThat(e.oldStatus()).isEqualTo(PENDING);
        assertThat(e.newStatus()).isEqualTo(SHORTLISTED);
        assertThat(e.message()).isEqualTo("Great profile!");
        assertThat(e.eventId()).isNotBlank();
    }

    @Test
    void rejectedChangePublishesNothing() {
        app(EMPLOYER, HIRED);
        assertThatThrownBy(() -> service.changeStatus(EMPLOYER, 1L, new StatusChangeRequest(REJECTED, null)))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(events);
    }

    @Test
    void otherEmployerSeesNothing() {
        app(99L, PENDING);
        assertThatThrownBy(() -> service.get(EMPLOYER, 1L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.addNote(EMPLOYER, 1L, new NoteRequest("x"))).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.resume(EMPLOYER, 1L)).isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(remote);
    }

    @Test
    void resumeIsTheCopyTakenAtApplyTime() {
        Application a = app(EMPLOYER, PENDING);
        a.setResumeSnapshot(JsonMapper.builder().build().writeValueAsString(new ResumeResponse(3L, 7L, "As submitted",
                null, null, null, null, true, null, List.of(), List.of(), List.of(), List.of(), List.of(), null, null)));

        assertThat(service.resume(EMPLOYER, 1L).title()).isEqualTo("As submitted");
        verifyNoInteractions(remote);   // later edits or deletion of the resume cannot change it
    }

    @Test
    void applicationsWithoutACopyReadTheLiveResumeEvenIfDeleted() {
        app(EMPLOYER, PENDING);
        service.resume(EMPLOYER, 1L);
        verify(remote).submittedResume(7L, 3L);
    }

    @Test
    void starToggles() {
        Application a = app(EMPLOYER, PENDING);
        assertThat(service.toggleStar(EMPLOYER, 1L).starred()).isTrue();
        assertThat(service.toggleStar(EMPLOYER, 1L).starred()).isFalse();
        assertThat(a.isStarred()).isFalse();
    }
}
