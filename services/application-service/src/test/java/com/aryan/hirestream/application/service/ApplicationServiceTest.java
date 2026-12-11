package com.aryan.hirestream.application.service;

import com.aryan.hirestream.application.client.RemoteLookups;
import com.aryan.hirestream.application.dto.ApplicationRequests.ApplyRequest;
import com.aryan.hirestream.application.dto.ApplicationRequests.WithdrawRequest;
import com.aryan.hirestream.application.entity.Application;
import com.aryan.hirestream.application.repository.ApplicationRepository;
import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.enums.ApplicationStatus;
import com.aryan.hirestream.common.enums.CompanyStatus;
import com.aryan.hirestream.common.enums.JobStatus;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ConflictException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.aryan.hirestream.common.event.ApplicationStatusChangedEvent;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;

import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ApplicationServiceTest {

    private static final Long ME = 7L;
    private static final String EMAIL = "neha@example.com";
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-08T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    private ApplicationRepository repo;
    private RemoteLookups remote;
    private ApplicationEventPublisher events;
    private ApplicationService service;

    @BeforeEach
    void setUp() {
        repo = mock(ApplicationRepository.class);
        remote = mock(RemoteLookups.class);
        events = mock(ApplicationEventPublisher.class);
        service = new ApplicationService(repo, remote, CLOCK, events, new SubmittedResumes(JsonMapper.builder().build(), remote));
        when(repo.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(remote.resumeOf(eq(ME), any())).thenReturn(resume());
        when(remote.fullName(ME)).thenReturn(Optional.of("Neha Sharma"));
    }

    private static JobResponse job(JobStatus status, LocalDate deadline) {
        return job(status, deadline, CompanyStatus.ACTIVE);
    }

    private static JobResponse job(JobStatus status, LocalDate deadline, CompanyStatus companyStatus) {
        return new JobResponse(10L, "Backend Engineer", null, null, null, null, 1L, "Acme Robotics", null, companyStatus, 2L,
                null, List.of(), List.of(), null, null, null, null, null, null, null, null, "INR", 1, deadline,
                status, null, null, null);
    }

    private static ResumeResponse resume() {
        return new ResumeResponse(3L, ME, "Backend", null, null, null, null, true,
                new ResumeResponse.PersonalInfo("Neha", "S", null, null, null, null, null, null, null, null),
                List.of(), List.of(), List.of(), List.of(), List.of(), null, null);
    }

    private static ApplyRequest apply() {
        return new ApplyRequest(10L, null, "Hi", null, null);
    }

    @Test
    void appliesWithSnapshotsAndDefaultResume() {
        when(remote.job(10L)).thenReturn(job(JobStatus.OPEN, TODAY));   // deadline today still OK

        var res = service.apply(ME, EMAIL, apply());

        assertThat(res.status()).isEqualTo(ApplicationStatus.PENDING);
        assertThat(res.jobTitle()).isEqualTo("Backend Engineer");
        assertThat(res.companyName()).isEqualTo("Acme Robotics");
        assertThat(res.resumeId()).isEqualTo(3L);
        assertThat(res.candidateName()).isEqualTo("Neha Sharma");
        verify(remote).resumeOf(ME, null);

        var saved = ArgumentCaptor.forClass(Application.class);
        verify(repo).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getResumeSnapshot()).contains("\"title\":\"Backend\"");   // resume copied at apply time
    }

    @Test
    void closedOrDraftJobIsRejected() {
        when(remote.job(10L)).thenReturn(job(JobStatus.CLOSED, null));
        assertThatThrownBy(() -> service.apply(ME, EMAIL, apply())).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not accepting");
    }

    @Test
    void jobOfASuspendedCompanyIsRejected() {
        when(remote.job(10L)).thenReturn(job(JobStatus.OPEN, null, CompanyStatus.SUSPENDED));
        assertThatThrownBy(() -> service.apply(ME, EMAIL, apply())).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not accepting");

        when(remote.job(10L)).thenReturn(job(JobStatus.OPEN, null, null));   // company-service down: still allowed
        assertThat(service.apply(ME, EMAIL, apply()).status()).isEqualTo(ApplicationStatus.PENDING);
    }

    @Test
    void passedDeadlineIsRejected() {
        when(remote.job(10L)).thenReturn(job(JobStatus.OPEN, TODAY.minusDays(1)));
        assertThatThrownBy(() -> service.apply(ME, EMAIL, apply())).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("deadline");
    }

    @Test
    void duplicateApplyIsConflictEvenUnderARace() {
        Application earlier = new Application();
        earlier.setStatus(ApplicationStatus.PENDING);
        when(repo.findByCandidateIdAndJobId(ME, 10L)).thenReturn(Optional.of(earlier));
        assertThatThrownBy(() -> service.apply(ME, EMAIL, apply())).isInstanceOf(ConflictException.class)
                .hasMessageContaining("already applied");

        earlier.setStatus(ApplicationStatus.WITHDRAWN);   // withdrawing is final, and the message says so
        assertThatThrownBy(() -> service.apply(ME, EMAIL, apply())).isInstanceOf(ConflictException.class)
                .hasMessageContaining("withdrew");

        when(repo.findByCandidateIdAndJobId(ME, 10L)).thenReturn(Optional.empty());
        when(remote.job(10L)).thenReturn(job(JobStatus.OPEN, null));
        when(repo.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("uk"));
        assertThatThrownBy(() -> service.apply(ME, EMAIL, apply())).isInstanceOf(ConflictException.class);
    }

    @Test
    void nameFallsBackToResumeWhenUserServiceIsDown() {
        when(remote.job(10L)).thenReturn(job(JobStatus.OPEN, null));
        when(remote.fullName(ME)).thenReturn(Optional.empty());
        assertThat(service.apply(ME, EMAIL, apply()).candidateName()).isEqualTo("Neha S");
    }

    private Application existing(Long owner, ApplicationStatus status) {
        Application a = new Application();
        a.setId(1L);
        a.setCandidateId(owner);
        a.setStatus(status);
        when(repo.findById(1L)).thenReturn(Optional.of(a));
        return a;
    }

    @Test
    void someoneElsesApplicationIsNotFound() {
        existing(99L, ApplicationStatus.PENDING);
        assertThatThrownBy(() -> service.getAsCandidate(ME, 1L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void withdrawOnlyWhileInProgress() {
        Application a = existing(ME, ApplicationStatus.SHORTLISTED);
        assertThat(service.withdraw(ME, 1L, new WithdrawRequest("Took another offer")).status())
                .isEqualTo(ApplicationStatus.WITHDRAWN);
        assertThat(a.getWithdrawnAt()).isNotNull();

        var captor = ArgumentCaptor.forClass(ApplicationStatusChangedEvent.class);
        verify(events).publishEvent(captor.capture());
        assertThat(captor.getValue().oldStatus()).isEqualTo(ApplicationStatus.SHORTLISTED);
        assertThat(captor.getValue().newStatus()).isEqualTo(ApplicationStatus.WITHDRAWN);

        existing(ME, ApplicationStatus.HIRED);
        assertThatThrownBy(() -> service.withdraw(ME, 1L, null)).isInstanceOf(BadRequestException.class);
        verifyNoMoreInteractions(events);   // no event for a rejected change
    }
}
