package com.aryan.hirestream.job.service;

import com.aryan.hirestream.common.dto.CompanyResponse;
import com.aryan.hirestream.common.enums.*;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ForbiddenException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.job.client.CompanyLookup;
import com.aryan.hirestream.job.dto.JobRequest;
import com.aryan.hirestream.job.entity.Job;
import com.aryan.hirestream.job.entity.JobCategory;
import com.aryan.hirestream.job.repository.JobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class JobServiceTest {

    private static final Long EMPLOYER = 2L;

    private JobRepository repo;
    private MetadataService metadata;
    private CompanyLookup companies;
    private JobService service;
    private final CompanyResponse acme = new CompanyResponse(10L, EMPLOYER, "Acme", "acme", null, null, "https://logo", null,
            null, null, null, null, CompanySize.SMALL, CompanyType.STARTUP, IndustryType.TECHNOLOGY,
            CompanyStatus.ACTIVE, null, List.of(), null, null);

    @BeforeEach
    void setUp() {
        repo = mock(JobRepository.class);
        metadata = mock(MetadataService.class);
        companies = mock(CompanyLookup.class);
        service = new JobService(repo, metadata, companies, Clock.systemUTC());

        JobCategory category = new JobCategory();
        category.setId(1L);
        category.setName("Engineering");
        category.setActive(true);
        when(metadata.category(1L)).thenReturn(category);
        when(metadata.activeSkills(any())).thenReturn(new HashSet<>());
        when(metadata.tagsByIds(any())).thenReturn(new HashSet<>());
        when(companies.activeCompanyOf(EMPLOYER)).thenReturn(acme);
        when(companies.byIds(anyCollection())).thenReturn(Map.of(10L, acme));
        when(repo.save(any(Job.class))).thenAnswer(inv -> {
            Job j = inv.getArgument(0);
            if (j.getId() == null) j.setId(100L);
            return j;
        });
    }

    private static JobRequest req(BigDecimal min, BigDecimal max) {
        return new JobRequest("Backend Engineer", "Build APIs", null, null, null, 1L, List.of(), List.of(),
                "Pune", null, "India", WorkMode.HYBRID, JobType.FULL_TIME, ExperienceLevel.JUNIOR,
                min, max, null, 2, LocalDate.now().plusDays(30));
    }

    private Job existing(JobStatus status, Long employerId) {
        Job j = new Job();
        j.setId(100L);
        j.setEmployerId(employerId);
        j.setCompanyId(10L);
        j.setStatus(status);
        JobCategory c = new JobCategory();
        c.setName("Engineering");
        j.setCategory(c);
        when(repo.findById(100L)).thenReturn(Optional.of(j));
        return j;
    }

    @Test
    void createMakesDraftForEmployersActiveCompany() {
        var res = service.create(EMPLOYER, req(BigDecimal.valueOf(800000), BigDecimal.valueOf(1200000)));

        assertThat(res.status()).isEqualTo(JobStatus.DRAFT);
        assertThat(res.companyId()).isEqualTo(10L);
        assertThat(res.companyName()).isEqualTo("Acme");
        assertThat(res.currency()).isEqualTo("INR");
    }

    @Test
    void minSalaryAboveMaxIsRejected() {
        assertThatThrownBy(() -> service.create(EMPLOYER, req(BigDecimal.TEN, BigDecimal.ONE)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void publishAndCloseFollowTheLifecycle() {
        Job j = existing(JobStatus.DRAFT, EMPLOYER);

        assertThat(service.publish(EMPLOYER, 100L).status()).isEqualTo(JobStatus.OPEN);
        assertThat(j.getPublishedAt()).isNotNull();
        assertThatThrownBy(() -> service.publish(EMPLOYER, 100L)).isInstanceOf(BadRequestException.class);

        assertThat(service.close(EMPLOYER, 100L).status()).isEqualTo(JobStatus.CLOSED);
        assertThatThrownBy(() -> service.update(EMPLOYER, 100L, req(null, null))).isInstanceOf(BadRequestException.class);
    }

    @Test
    void onlyOwnerCanManageAndOnlyDraftsCanBeDeleted() {
        existing(JobStatus.OPEN, EMPLOYER);
        assertThatThrownBy(() -> service.close(99L, 100L)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.delete(EMPLOYER, 100L)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void draftIsHiddenFromOthers() {
        existing(JobStatus.DRAFT, EMPLOYER);
        assertThat(service.getVisible(100L, EMPLOYER).status()).isEqualTo(JobStatus.DRAFT);
        assertThatThrownBy(() -> service.getVisible(100L, 77L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void openJobOfASuspendedCompanyIsHiddenFromOthers() {
        existing(JobStatus.OPEN, EMPLOYER);
        CompanyResponse suspended = new CompanyResponse(10L, EMPLOYER, "Acme", "acme", null, null, null, null,
                null, null, null, null, CompanySize.SMALL, CompanyType.STARTUP, IndustryType.TECHNOLOGY,
                CompanyStatus.SUSPENDED, null, List.of(), null, null);
        when(companies.byIds(anyCollection())).thenReturn(Map.of(10L, suspended));

        assertThatThrownBy(() -> service.getVisible(100L, 77L)).isInstanceOf(ResourceNotFoundException.class);
        assertThat(service.getVisible(100L, EMPLOYER).companyStatus()).isEqualTo(CompanyStatus.SUSPENDED);   // owner still sees it
    }

    @Test
    void jobsStillReturnedWhenCompanyServiceIsDown() {
        existing(JobStatus.OPEN, EMPLOYER);
        when(companies.byIds(anyCollection())).thenReturn(Map.of());

        var res = service.getVisible(100L, 77L);
        assertThat(res.id()).isEqualTo(100L);
        assertThat(res.companyName()).isNull();
    }
}
