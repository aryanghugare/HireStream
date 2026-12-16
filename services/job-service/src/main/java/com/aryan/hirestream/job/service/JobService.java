package com.aryan.hirestream.job.service;

import com.aryan.hirestream.common.dto.CompanyResponse;
import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.PageResponse;
import com.aryan.hirestream.common.enums.JobStatus;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ForbiddenException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.job.client.CompanyLookup;
import com.aryan.hirestream.job.dto.JobRequest;
import com.aryan.hirestream.job.dto.JobSearchCriteria;
import com.aryan.hirestream.job.repository.JobSpecifications;
import com.aryan.hirestream.job.entity.Job;
import com.aryan.hirestream.job.entity.JobCategory;
import com.aryan.hirestream.job.mapper.JobMapper;
import com.aryan.hirestream.job.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.aryan.hirestream.common.enums.JobStatus.*;

/** Employer-side job postings: create, edit, publish, close, delete. */
@Service
@RequiredArgsConstructor
public class JobService {

    /** Statuses in which an employer may still edit the posting. */
    private static final Set<JobStatus> EDITABLE = Set.of(DRAFT, OPEN);
    private static final int MAX_PAGE_SIZE = 100;

    private final JobRepository jobRepository;
    private final MetadataService metadataService;
    private final CompanyLookup companyLookup;
    private final Clock clock;

    @Transactional
    public JobResponse create(Long employerId, JobRequest req) {
        Job job = new Job();
        apply(job, req); // local validation first: no remote call for an invalid request
        CompanyResponse company = companyLookup.activeCompanyOf(employerId);
        job.setEmployerId(employerId);
        job.setCompanyId(company.id());
        job.setStatus(DRAFT);
        return JobMapper.toResponse(jobRepository.save(job), company);
    }

    @Transactional
    public JobResponse update(Long employerId, Long jobId, JobRequest req) {
        Job job = owned(employerId, jobId);
        if (!EDITABLE.contains(job.getStatus())) {
            throw new BadRequestException("A " + job.getStatus() + " job cannot be edited");
        }
        apply(job, req);
        return withCompany(jobRepository.save(job));
    }

    /** DRAFT -> OPEN. Company must still be verified and the deadline not passed. */
    @Transactional
    public JobResponse publish(Long employerId, Long jobId) {
        Job job = owned(employerId, jobId);
        if (job.getStatus() != DRAFT) {
            throw new BadRequestException("Only DRAFT jobs can be published (current: " + job.getStatus() + ")");
        }
        if (job.getApplicationDeadline() != null && job.getApplicationDeadline().isBefore(LocalDate.now(clock))) {
            throw new BadRequestException("Application deadline has passed; update it before publishing");
        }
        CompanyResponse company = companyLookup.activeCompanyOf(employerId);
        job.setStatus(OPEN);
        job.setPublishedAt(Instant.now());
        return JobMapper.toResponse(jobRepository.save(job), company);
    }

    /** OPEN -> CLOSED (stops new applications). */
    @Transactional
    public JobResponse close(Long employerId, Long jobId) {
        Job job = owned(employerId, jobId);
        if (job.getStatus() != OPEN) {
            throw new BadRequestException("Only OPEN jobs can be closed (current: " + job.getStatus() + ")");
        }
        job.setStatus(CLOSED);
        job.setClosedAt(Instant.now());
        return withCompany(jobRepository.save(job));
    }

    /** Only drafts can be deleted; published jobs may have applications, so they are closed instead. */
    @Transactional
    public void delete(Long employerId, Long jobId) {
        Job job = owned(employerId, jobId);
        if (job.getStatus() != DRAFT) {
            throw new BadRequestException("Only DRAFT jobs can be deleted; close the job instead");
        }
        jobRepository.delete(job);
    }

    @Transactional(readOnly = true)
    public PageResponse<JobResponse> mine(Long employerId, JobStatus status, int page, int size) {
        Page<Job> jobs = jobRepository.findMine(employerId, status,
                PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE), Sort.by(Sort.Direction.DESC, "createdAt")));
        return toPage(jobs);
    }

    /**
     * Public job search: only OPEN jobs of companies in good standing, newest first by default.
     * (Before, a suspended company's jobs stayed searchable.)
     */
    @Transactional(readOnly = true)
    public PageResponse<JobResponse> search(JobSearchCriteria criteria, int page, int size) {
        Sort sort = criteria.sort() == JobSearchCriteria.SortBy.SALARY
                ? Sort.by(Sort.Order.desc("maxSalary").nullsLast(), Sort.Order.desc("publishedAt"))
                : Sort.by(Sort.Direction.DESC, "publishedAt");
        return toPage(jobRepository.findAll(
                JobSpecifications.publicSearch(criteria, LocalDate.now(clock), companyLookup.blockedCompanyIds()),
                pageRequest(page, size, sort)));
    }

    /** Everything public search can return, newest first, without filters (ai-service indexing). */
    @Transactional(readOnly = true)
    public List<JobResponse> visible(int page, int size) {
        JobSearchCriteria all = new JobSearchCriteria(null, null, null, null, null, null, null, null, null, null, null);
        return search(all, page, size).content();
    }

    /** Admin: every job in any status. */
    @Transactional(readOnly = true)
    public PageResponse<JobResponse> adminList(JobStatus status, int page, int size) {
        return toPage(jobRepository.findAllByStatus(status, pageRequest(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))));
    }

    private static PageRequest pageRequest(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE), sort);
    }

    /**
     * OPEN jobs of companies in good standing are visible to everyone; anything else only to the
     * employer who owns the job.
     */
    @Transactional(readOnly = true)
    public JobResponse getVisible(Long jobId, Long viewerId) {
        Job job = find(jobId);
        boolean owner = job.getEmployerId().equals(viewerId);
        if (job.getStatus() != OPEN && !owner) {
            throw new ResourceNotFoundException("Job not found with id " + jobId);
        }
        JobResponse response = withCompany(job);
        if (!response.companyAllowed() && !owner) {
            throw new ResourceNotFoundException("Job not found with id " + jobId);
        }
        return response;
    }

    /** For other services: any status. */
    @Transactional(readOnly = true)
    public JobResponse getAny(Long jobId) {
        return withCompany(find(jobId));
    }

    /** For other services: many jobs (any status) with one company batch call. Unknown ids are skipped. */
    @Transactional(readOnly = true)
    public List<JobResponse> getAnyByIds(List<Long> jobIds) {
        List<Job> jobs = jobRepository.findAllById(jobIds);
        Map<Long, CompanyResponse> companies = companyLookup.byIds(
                jobs.stream().map(Job::getCompanyId).distinct().toList());
        return jobs.stream().map(j -> JobMapper.toResponse(j, companies.get(j.getCompanyId()))).toList();
    }

    /** Maps a page of jobs with ONE batch call to company-service (not one call per job). */
    PageResponse<JobResponse> toPage(Page<Job> jobs) {
        Map<Long, CompanyResponse> companies = companyLookup.byIds(
                jobs.getContent().stream().map(Job::getCompanyId).distinct().toList());
        return PageResponse.from(jobs, j -> JobMapper.toResponse(j, companies.get(j.getCompanyId())));
    }

    private JobResponse withCompany(Job job) {
        return JobMapper.toResponse(job, companyLookup.byIds(List.of(job.getCompanyId())).get(job.getCompanyId()));
    }

    Job find(Long jobId) {
        return jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with id " + jobId));
    }

    private Job owned(Long employerId, Long jobId) {
        Job job = find(jobId);
        if (!job.getEmployerId().equals(employerId)) {
            throw new ForbiddenException("You can only manage your own jobs");
        }
        return job;
    }

    private void apply(Job job, JobRequest req) {
        if (req.minSalary() != null && req.maxSalary() != null && req.minSalary().compareTo(req.maxSalary()) > 0) {
            throw new BadRequestException("minSalary cannot be greater than maxSalary");
        }
        JobCategory category = metadataService.category(req.categoryId());
        if (!category.isActive()) {
            throw new BadRequestException("Category is not active: " + category.getName());
        }
        job.setTitle(req.title().trim());
        job.setDescription(req.description());
        job.setRequirements(req.requirements());
        job.setResponsibilities(req.responsibilities());
        job.setBenefits(req.benefits());
        job.setCategory(category);
        job.setSkills(metadataService.activeSkills(req.skillIds()));
        job.setTags(metadataService.tagsByIds(req.tagIds()));
        job.setCity(req.city());
        job.setState(req.state());
        job.setCountry(req.country());
        job.setWorkMode(req.workMode());
        job.setJobType(req.jobType());
        job.setExperienceLevel(req.experienceLevel());
        job.setMinSalary(req.minSalary());
        job.setMaxSalary(req.maxSalary());
        job.setCurrency(req.currency() == null ? "INR" : req.currency());
        job.setOpenings(req.openings() == null ? 1 : req.openings());
        job.setApplicationDeadline(req.applicationDeadline());
    }
}
