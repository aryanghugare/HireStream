package com.aryan.hirestream.resume.service;

import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.enums.ResumeTemplate;
import com.aryan.hirestream.common.enums.ResumeVisibility;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.resume.dto.ResumeRequests.PersonalInfoRequest;
import com.aryan.hirestream.resume.dto.ResumeRequests.ResumeRequest;
import com.aryan.hirestream.resume.dto.ResumeSummary;
import com.aryan.hirestream.resume.entity.PersonalInfo;
import com.aryan.hirestream.resume.entity.Resume;
import com.aryan.hirestream.resume.mapper.ResumeMapper;
import com.aryan.hirestream.resume.repository.EducationRepository;
import com.aryan.hirestream.resume.repository.LanguageRepository;
import com.aryan.hirestream.resume.repository.ProjectRepository;
import com.aryan.hirestream.resume.repository.ResumeSkillRepository;
import com.aryan.hirestream.resume.repository.ResumeRepository;
import com.aryan.hirestream.resume.repository.WorkExperienceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ResumeService {

    static final int MAX_RESUMES = 10;

    private final ResumeRepository resumeRepository;
    private final WorkExperienceRepository workRepository;
    private final EducationRepository educationRepository;
    private final ProjectRepository projectRepository;
    private final ResumeSkillRepository skillRepository;
    private final LanguageRepository languageRepository;

    @Transactional
    public ResumeResponse create(Long candidateId, ResumeRequest req) {
        if (resumeRepository.countByCandidateIdAndActiveTrue(candidateId) >= MAX_RESUMES) {
            throw new BadRequestException("You can have at most " + MAX_RESUMES + " resumes");
        }
        Resume r = new Resume();
        r.setCandidateId(candidateId);
        applyFields(r, req);
        // the first resume becomes the default automatically
        r.setDefault(resumeRepository.findByCandidateIdAndActiveTrueAndIsDefaultTrue(candidateId).isEmpty());
        return full(resumeRepository.save(r));
    }

    @Transactional(readOnly = true)
    public List<ResumeSummary> mine(Long candidateId) {
        return resumeRepository.findByCandidateIdAndActiveTrueOrderByIsDefaultDescUpdatedAtDesc(candidateId)
                .stream().map(ResumeMapper::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public ResumeResponse get(Long candidateId, Long resumeId) {
        return full(owned(candidateId, resumeId));
    }

    @Transactional
    public ResumeResponse update(Long candidateId, Long resumeId, ResumeRequest req) {
        Resume r = owned(candidateId, resumeId);
        applyFields(r, req);
        return full(resumeRepository.save(r));
    }

    @Transactional
    public ResumeResponse updatePersonalInfo(Long candidateId, Long resumeId, PersonalInfoRequest req) {
        Resume r = owned(candidateId, resumeId);
        PersonalInfo p = r.getPersonalInfo() == null ? new PersonalInfo() : r.getPersonalInfo();
        p.setFirstName(req.firstName());
        p.setLastName(req.lastName());
        p.setHeadline(req.headline());
        p.setEmail(req.email());
        p.setPhone(req.phone());
        p.setCity(req.city());
        p.setCountry(req.country());
        p.setLinkedinUrl(req.linkedinUrl());
        p.setGithubUrl(req.githubUrl());
        p.setPortfolioUrl(req.portfolioUrl());
        r.setPersonalInfo(p);
        return full(resumeRepository.save(r));
    }

    /** Makes this resume the default and un-defaults the previous one. */
    @Transactional
    public ResumeResponse makeDefault(Long candidateId, Long resumeId) {
        Resume r = owned(candidateId, resumeId);
        resumeRepository.findByCandidateIdAndActiveTrueAndIsDefaultTrue(candidateId)
                .filter(old -> !old.getId().equals(r.getId()))
                .ifPresent(old -> {
                    old.setDefault(false);
                    resumeRepository.saveAndFlush(old);
                });
        r.setDefault(true);
        return full(resumeRepository.save(r));
    }

    /**
     * Soft delete (applications may reference it). If it was the default, the most recently
     * updated remaining resume becomes the default, so the candidate is never left without one.
     * (Reference bug: deleting the default left no default.)
     */
    @Transactional
    public void delete(Long candidateId, Long resumeId) {
        Resume r = owned(candidateId, resumeId);
        boolean wasDefault = r.isDefault();
        r.setActive(false);
        r.setDefault(false);
        resumeRepository.saveAndFlush(r);
        if (wasDefault) {
            resumeRepository.findByCandidateIdAndActiveTrueOrderByIsDefaultDescUpdatedAtDesc(candidateId)
                    .stream().findFirst()
                    .ifPresent(next -> {
                        next.setDefault(true);
                        resumeRepository.save(next);
                    });
        }
    }

    /** The candidate's active resume, or 404 (also 404 for someone else's resume: don't reveal it exists). */
    public Resume owned(Long candidateId, Long resumeId) {
        Resume r = resumeRepository.findByIdAndActiveTrue(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id " + resumeId));
        if (!r.getCandidateId().equals(candidateId)) {
            throw new ResourceNotFoundException("Resume not found with id " + resumeId);
        }
        return r;
    }

    /** Resume + all its sections. */
    public ResumeResponse full(Resume r) {
        Long id = r.getId();
        if (id == null) {
            return ResumeMapper.toResponse(r, List.of(), List.of(), List.of(), List.of(), List.of());
        }
        return ResumeMapper.toResponse(r,
                workRepository.findByResume_IdOrderByDisplayOrderAscStartDateDesc(id).stream().map(ResumeMapper::toResponse).toList(),
                educationRepository.findByResume_IdOrderByDisplayOrderAscStartDateDesc(id).stream().map(ResumeMapper::toResponse).toList(),
                projectRepository.findByResume_IdOrderByDisplayOrderAscIdAsc(id).stream().map(ResumeMapper::toResponse).toList(),
                skillRepository.findByResume_IdOrderByIdAsc(id).stream().map(ResumeMapper::toResponse).toList(),
                languageRepository.findByResume_IdOrderByIdAsc(id).stream().map(ResumeMapper::toResponse).toList());
    }

    private static void applyFields(Resume r, ResumeRequest req) {
        r.setTitle(req.title().trim());
        r.setSummary(req.summary());
        r.setTemplate(req.template() == null ? ResumeTemplate.PROFESSIONAL : req.template());
        r.setVisibility(req.visibility() == null ? ResumeVisibility.PRIVATE : req.visibility());
    }
}
