package com.aryan.hirestream.preference.service;

import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.PageResponse;
import com.aryan.hirestream.common.enums.CompanyStatus;
import com.aryan.hirestream.common.enums.JobStatus;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ConflictException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.preference.client.JobLookup;
import com.aryan.hirestream.preference.dto.SavedJobResponse;
import com.aryan.hirestream.preference.entity.SavedJob;
import com.aryan.hirestream.preference.repository.SavedJobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SavedJobServiceTest {

    private static final Long CANDIDATE = 7L;
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 16);

    private SavedJobRepository repo;
    private JobLookup jobs;
    private SavedJobService service;

    @BeforeEach
    void setUp() {
        repo = mock(SavedJobRepository.class);
        jobs = mock(JobLookup.class);
        service = new SavedJobService(repo, jobs, Clock.fixed(Instant.parse("2026-12-16T06:00:00Z"), ZoneOffset.UTC));
        when(repo.saveAndFlush(any())).thenAnswer(inv -> {
            SavedJob s = inv.getArgument(0);
            s.setId(100L);
            return s;
        });
    }

    private static JobResponse job(long id, JobStatus status, CompanyStatus company, LocalDate deadline) {
        return new JobResponse(id, "Java Developer " + id, null, null, null, null, 10L, "Acme", null, company, 2L,
                null, List.of(), List.of(), "Pune", null, "India", null, null, null, null, null, "INR", 1,
                deadline, status, null, null, Instant.parse("2026-12-01T00:00:00Z"));
    }

    @Test
    void save_openJob_storesTitleAndCompanySnapshot() {
        when(jobs.job(5L)).thenReturn(job(5, JobStatus.OPEN, CompanyStatus.ACTIVE, TODAY));

        SavedJobResponse r = service.save(CANDIDATE, 5L);

        ArgumentCaptor<SavedJob> saved = ArgumentCaptor.forClass(SavedJob.class);
        verify(repo).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getJobTitle()).isEqualTo("Java Developer 5");
        assertThat(saved.getValue().getCompanyName()).isEqualTo("Acme");
        assertThat(r.available()).isTrue();     // deadline today still counts
    }

    @Test
    void save_twice_is409() {
        when(repo.existsByCandidateIdAndJobId(CANDIDATE, 5L)).thenReturn(true);
        assertThatThrownBy(() -> service.save(CANDIDATE, 5L)).isInstanceOf(ConflictException.class);
        verifyNoInteractions(jobs);
    }

    @Test
    void save_atTheLimit_is400() {
        when(repo.countByCandidateId(CANDIDATE)).thenReturn((long) SavedJobService.MAX_SAVED);
        assertThatThrownBy(() -> service.save(CANDIDATE, 5L)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void save_draftClosedOrSuspendedCompany_isSame404AsMissing() {
        when(jobs.job(1L)).thenReturn(job(1, JobStatus.DRAFT, CompanyStatus.ACTIVE, null));
        when(jobs.job(2L)).thenReturn(job(2, JobStatus.CLOSED, CompanyStatus.ACTIVE, null));
        when(jobs.job(3L)).thenReturn(job(3, JobStatus.OPEN, CompanyStatus.SUSPENDED, null));
        for (long id = 1; id <= 3; id++) {
            long jobId = id;
            assertThatThrownBy(() -> service.save(CANDIDATE, jobId))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Job not found with id " + jobId);
        }
        verify(repo, never()).saveAndFlush(any());
    }

    @Test
    void save_afterDeadline_is400() {
        when(jobs.job(5L)).thenReturn(job(5, JobStatus.OPEN, CompanyStatus.ACTIVE, TODAY.minusDays(1)));
        assertThatThrownBy(() -> service.save(CANDIDATE, 5L)).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("deadline");
    }

    @Test
    void save_doubleClickRace_is409NotA500() {
        when(jobs.job(5L)).thenReturn(job(5, JobStatus.OPEN, CompanyStatus.ACTIVE, null));
        doThrow(new DataIntegrityViolationException("duplicate key")).when(repo).saveAndFlush(any());
        assertThatThrownBy(() -> service.save(CANDIDATE, 5L)).isInstanceOf(ConflictException.class);
    }

    private SavedJob stored(long id, long jobId, String title) {
        SavedJob s = new SavedJob();
        s.setId(id);
        s.setCandidateId(CANDIDATE);
        s.setJobId(jobId);
        s.setJobTitle(title);
        s.setCompanyName("Old Co");
        return s;
    }

    @Test
    void mine_marksClosedAndDeletedJobsUnavailable_withLiveDetails() {
        when(repo.findByCandidateId(eq(CANDIDATE), any(Pageable.class))).thenReturn(new PageImpl<>(
                List.of(stored(1, 5, "Old title"), stored(2, 6, "Closed one"), stored(3, 7, "Deleted one")),
                PageRequest.of(0, 20), 3));
        when(jobs.byIds(List.of(5L, 6L, 7L))).thenReturn(Optional.of(Map.of(
                5L, job(5, JobStatus.OPEN, CompanyStatus.ACTIVE, null),
                6L, job(6, JobStatus.CLOSED, CompanyStatus.ACTIVE, null))));

        PageResponse<SavedJobResponse> page = service.mine(CANDIDATE, 0, 20);

        assertThat(page.content()).extracting(SavedJobResponse::jobTitle, SavedJobResponse::available)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("Java Developer 5", true),   // live title wins
                        org.assertj.core.groups.Tuple.tuple("Java Developer 6", false),
                        org.assertj.core.groups.Tuple.tuple("Deleted one", false));      // snapshot kept
    }

    @Test
    void mine_whenJobServiceDown_showsSnapshotsWithUnknownAvailability() {
        when(repo.findByCandidateId(eq(CANDIDATE), any(Pageable.class))).thenReturn(new PageImpl<>(
                List.of(stored(1, 5, "Snapshot title")), PageRequest.of(0, 20), 1));
        when(jobs.byIds(any())).thenReturn(Optional.empty());

        SavedJobResponse r = service.mine(CANDIDATE, 0, 20).content().getFirst();

        assertThat(r.jobTitle()).isEqualTo("Snapshot title");
        assertThat(r.companyName()).isEqualTo("Old Co");
        assertThat(r.available()).isNull();
        assertThat(r.job()).isNull();
    }

    @Test
    void mine_pageSizeIsCapped() {
        when(repo.findByCandidateId(eq(CANDIDATE), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        when(jobs.byIds(any())).thenReturn(Optional.of(Map.of()));
        service.mine(CANDIDATE, -3, 1000);
        ArgumentCaptor<Pageable> p = ArgumentCaptor.forClass(Pageable.class);
        verify(repo).findByCandidateId(eq(CANDIDATE), p.capture());
        assertThat(p.getValue().getPageNumber()).isZero();
        assertThat(p.getValue().getPageSize()).isEqualTo(SavedJobService.MAX_PAGE_SIZE);
    }

    @Test
    void unsave_jobNotSaved_is404() {
        when(repo.findByCandidateIdAndJobId(CANDIDATE, 5L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.unsave(CANDIDATE, 5L)).isInstanceOf(ResourceNotFoundException.class);
        verify(repo, never()).delete(any());
    }
}
