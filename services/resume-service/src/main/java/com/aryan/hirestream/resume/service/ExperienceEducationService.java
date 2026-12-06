package com.aryan.hirestream.resume.service;

import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.resume.dto.SectionRequests.EducationRequest;
import com.aryan.hirestream.resume.dto.SectionRequests.WorkExperienceRequest;
import com.aryan.hirestream.resume.entity.Education;
import com.aryan.hirestream.resume.entity.Resume;
import com.aryan.hirestream.resume.entity.WorkExperience;
import com.aryan.hirestream.resume.mapper.ResumeMapper;
import com.aryan.hirestream.resume.repository.EducationRepository;
import com.aryan.hirestream.resume.repository.WorkExperienceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Work experience and education. Every item is loaded by (itemId, resumeId) after the resume's
 * owner is checked, so an item from another resume can never be read or changed through this one.
 */
@Service
@RequiredArgsConstructor
public class ExperienceEducationService {

    static final int MAX_ITEMS = 30;

    private final ResumeService resumeService;
    private final WorkExperienceRepository workRepository;
    private final EducationRepository educationRepository;

    // ---- work experience

    @Transactional(readOnly = true)
    public List<ResumeResponse.WorkExperience> listWork(Long candidateId, Long resumeId) {
        resumeService.owned(candidateId, resumeId);
        return workRepository.findByResume_IdOrderByDisplayOrderAscStartDateDesc(resumeId)
                .stream().map(ResumeMapper::toResponse).toList();
    }

    @Transactional
    public ResumeResponse.WorkExperience addWork(Long candidateId, Long resumeId, WorkExperienceRequest req) {
        Resume resume = resumeService.owned(candidateId, resumeId);
        if (workRepository.countByResume_Id(resumeId) >= MAX_ITEMS) {
            throw new BadRequestException("A resume can have at most " + MAX_ITEMS + " work experiences");
        }
        WorkExperience w = new WorkExperience();
        w.setResume(resume);
        apply(w, req);
        return ResumeMapper.toResponse(workRepository.save(w));
    }

    @Transactional
    public ResumeResponse.WorkExperience updateWork(Long candidateId, Long resumeId, Long id, WorkExperienceRequest req) {
        resumeService.owned(candidateId, resumeId);
        WorkExperience w = workRepository.findByIdAndResume_Id(id, resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Work experience not found with id " + id));
        apply(w, req);
        return ResumeMapper.toResponse(workRepository.save(w));
    }

    @Transactional
    public void deleteWork(Long candidateId, Long resumeId, Long id) {
        resumeService.owned(candidateId, resumeId);
        WorkExperience w = workRepository.findByIdAndResume_Id(id, resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Work experience not found with id " + id));
        workRepository.delete(w);
    }

    // ---- education

    @Transactional(readOnly = true)
    public List<ResumeResponse.Education> listEducation(Long candidateId, Long resumeId) {
        resumeService.owned(candidateId, resumeId);
        return educationRepository.findByResume_IdOrderByDisplayOrderAscStartDateDesc(resumeId)
                .stream().map(ResumeMapper::toResponse).toList();
    }

    @Transactional
    public ResumeResponse.Education addEducation(Long candidateId, Long resumeId, EducationRequest req) {
        Resume resume = resumeService.owned(candidateId, resumeId);
        if (educationRepository.countByResume_Id(resumeId) >= MAX_ITEMS) {
            throw new BadRequestException("A resume can have at most " + MAX_ITEMS + " education entries");
        }
        Education e = new Education();
        e.setResume(resume);
        apply(e, req);
        return ResumeMapper.toResponse(educationRepository.save(e));
    }

    @Transactional
    public ResumeResponse.Education updateEducation(Long candidateId, Long resumeId, Long id, EducationRequest req) {
        resumeService.owned(candidateId, resumeId);
        Education e = educationRepository.findByIdAndResume_Id(id, resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Education not found with id " + id));
        apply(e, req);
        return ResumeMapper.toResponse(educationRepository.save(e));
    }

    @Transactional
    public void deleteEducation(Long candidateId, Long resumeId, Long id) {
        resumeService.owned(candidateId, resumeId);
        Education e = educationRepository.findByIdAndResume_Id(id, resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Education not found with id " + id));
        educationRepository.delete(e);
    }

    // ---- helpers

    private static void apply(WorkExperience w, WorkExperienceRequest req) {
        boolean current = Boolean.TRUE.equals(req.currentJob());
        DateRanges.check(req.startDate(), req.endDate(), current);
        w.setCompanyName(req.companyName().trim());
        w.setJobTitle(req.jobTitle().trim());
        w.setEmploymentType(req.employmentType());
        w.setLocation(req.location());
        w.setStartDate(req.startDate());
        w.setEndDate(req.endDate());
        w.setCurrentJob(current);
        w.setDescription(req.description());
        w.setTechnologies(new ArrayList<>(req.technologies() == null ? List.of()
                : req.technologies().stream().map(String::trim).distinct().toList()));
        w.setDisplayOrder(req.displayOrder() == null ? 0 : req.displayOrder());
    }

    private static void apply(Education e, EducationRequest req) {
        boolean current = Boolean.TRUE.equals(req.current());
        DateRanges.check(req.startDate(), req.endDate(), current);
        e.setInstitutionName(req.institutionName().trim());
        e.setDegree(req.degree().trim());
        e.setFieldOfStudy(req.fieldOfStudy());
        e.setGrade(req.grade());
        e.setStartDate(req.startDate());
        e.setEndDate(req.endDate());
        e.setCurrent(current);
        e.setDescription(req.description());
        e.setDisplayOrder(req.displayOrder() == null ? 0 : req.displayOrder());
    }
}
