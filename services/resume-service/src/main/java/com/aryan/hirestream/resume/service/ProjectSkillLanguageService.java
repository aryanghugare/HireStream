package com.aryan.hirestream.resume.service;

import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ConflictException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.resume.dto.SectionRequests.LanguageRequest;
import com.aryan.hirestream.resume.dto.SectionRequests.ProjectRequest;
import com.aryan.hirestream.resume.dto.SectionRequests.SkillRequest;
import com.aryan.hirestream.resume.entity.Language;
import com.aryan.hirestream.resume.entity.Project;
import com.aryan.hirestream.resume.entity.Resume;
import com.aryan.hirestream.resume.entity.ResumeSkill;
import com.aryan.hirestream.resume.mapper.ResumeMapper;
import com.aryan.hirestream.resume.repository.LanguageRepository;
import com.aryan.hirestream.resume.repository.ProjectRepository;
import com.aryan.hirestream.resume.repository.ResumeSkillRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Projects, skills and languages. Same rules as {@link ExperienceEducationService}: the resume's
 * owner is checked first and every item is loaded by (itemId, resumeId). Skill and language
 * names are unique per resume, ignoring case (the reference allowed "Java" twice).
 */
@Service
@RequiredArgsConstructor
public class ProjectSkillLanguageService {

    static final int MAX_PROJECTS = 30;
    static final int MAX_SKILLS = 50;
    static final int MAX_LANGUAGES = 15;
    private static final long NONE = -1L;

    private final ResumeService resumeService;
    private final ProjectRepository projectRepository;
    private final ResumeSkillRepository skillRepository;
    private final LanguageRepository languageRepository;

    // ---- projects

    @Transactional(readOnly = true)
    public List<ResumeResponse.Project> listProjects(Long candidateId, Long resumeId) {
        resumeService.owned(candidateId, resumeId);
        return projectRepository.findByResume_IdOrderByDisplayOrderAscIdAsc(resumeId)
                .stream().map(ResumeMapper::toResponse).toList();
    }

    @Transactional
    public ResumeResponse.Project addProject(Long candidateId, Long resumeId, ProjectRequest req) {
        Resume resume = resumeService.owned(candidateId, resumeId);
        limit(projectRepository.countByResume_Id(resumeId), MAX_PROJECTS, "projects");
        Project p = new Project();
        p.setResume(resume);
        apply(p, req);
        return ResumeMapper.toResponse(projectRepository.save(p));
    }

    @Transactional
    public ResumeResponse.Project updateProject(Long candidateId, Long resumeId, Long id, ProjectRequest req) {
        resumeService.owned(candidateId, resumeId);
        Project p = projectRepository.findByIdAndResume_Id(id, resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id " + id));
        apply(p, req);
        return ResumeMapper.toResponse(projectRepository.save(p));
    }

    @Transactional
    public void deleteProject(Long candidateId, Long resumeId, Long id) {
        resumeService.owned(candidateId, resumeId);
        projectRepository.delete(projectRepository.findByIdAndResume_Id(id, resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id " + id)));
    }

    // ---- skills

    @Transactional(readOnly = true)
    public List<ResumeResponse.Skill> listSkills(Long candidateId, Long resumeId) {
        resumeService.owned(candidateId, resumeId);
        return skillRepository.findByResume_IdOrderByIdAsc(resumeId).stream().map(ResumeMapper::toResponse).toList();
    }

    @Transactional
    public ResumeResponse.Skill addSkill(Long candidateId, Long resumeId, SkillRequest req) {
        Resume resume = resumeService.owned(candidateId, resumeId);
        limit(skillRepository.countByResume_Id(resumeId), MAX_SKILLS, "skills");
        String name = req.name().trim();
        uniqueSkill(resumeId, name, NONE);
        ResumeSkill s = new ResumeSkill();
        s.setResume(resume);
        s.setName(name);
        s.setProficiency(req.proficiency());
        s.setYearsOfExperience(req.yearsOfExperience());
        return ResumeMapper.toResponse(skillRepository.save(s));
    }

    @Transactional
    public ResumeResponse.Skill updateSkill(Long candidateId, Long resumeId, Long id, SkillRequest req) {
        resumeService.owned(candidateId, resumeId);
        ResumeSkill s = skillRepository.findByIdAndResume_Id(id, resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found with id " + id));
        String name = req.name().trim();
        uniqueSkill(resumeId, name, id);
        s.setName(name);
        s.setProficiency(req.proficiency());
        s.setYearsOfExperience(req.yearsOfExperience());
        return ResumeMapper.toResponse(skillRepository.save(s));
    }

    @Transactional
    public void deleteSkill(Long candidateId, Long resumeId, Long id) {
        resumeService.owned(candidateId, resumeId);
        skillRepository.delete(skillRepository.findByIdAndResume_Id(id, resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found with id " + id)));
    }

    // ---- languages

    @Transactional(readOnly = true)
    public List<ResumeResponse.Language> listLanguages(Long candidateId, Long resumeId) {
        resumeService.owned(candidateId, resumeId);
        return languageRepository.findByResume_IdOrderByIdAsc(resumeId).stream().map(ResumeMapper::toResponse).toList();
    }

    @Transactional
    public ResumeResponse.Language addLanguage(Long candidateId, Long resumeId, LanguageRequest req) {
        Resume resume = resumeService.owned(candidateId, resumeId);
        limit(languageRepository.countByResume_Id(resumeId), MAX_LANGUAGES, "languages");
        String name = req.name().trim();
        uniqueLanguage(resumeId, name, NONE);
        Language l = new Language();
        l.setResume(resume);
        l.setName(name);
        l.setProficiency(req.proficiency());
        return ResumeMapper.toResponse(languageRepository.save(l));
    }

    @Transactional
    public ResumeResponse.Language updateLanguage(Long candidateId, Long resumeId, Long id, LanguageRequest req) {
        resumeService.owned(candidateId, resumeId);
        Language l = languageRepository.findByIdAndResume_Id(id, resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Language not found with id " + id));
        String name = req.name().trim();
        uniqueLanguage(resumeId, name, id);
        l.setName(name);
        l.setProficiency(req.proficiency());
        return ResumeMapper.toResponse(languageRepository.save(l));
    }

    @Transactional
    public void deleteLanguage(Long candidateId, Long resumeId, Long id) {
        resumeService.owned(candidateId, resumeId);
        languageRepository.delete(languageRepository.findByIdAndResume_Id(id, resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Language not found with id " + id)));
    }

    // ---- helpers

    private void uniqueSkill(Long resumeId, String name, Long selfId) {
        if (skillRepository.existsByResume_IdAndNameIgnoreCaseAndIdNot(resumeId, name, selfId)) {
            throw new ConflictException("Skill '" + name + "' is already on this resume");
        }
    }

    private void uniqueLanguage(Long resumeId, String name, Long selfId) {
        if (languageRepository.existsByResume_IdAndNameIgnoreCaseAndIdNot(resumeId, name, selfId)) {
            throw new ConflictException("Language '" + name + "' is already on this resume");
        }
    }

    private static void limit(long count, int max, String what) {
        if (count >= max) {
            throw new BadRequestException("A resume can have at most " + max + " " + what);
        }
    }

    private static void apply(Project p, ProjectRequest req) {
        DateRanges.check(req.startDate(), req.endDate(), false);
        p.setTitle(req.title().trim());
        p.setDescription(req.description());
        p.setProjectUrl(req.projectUrl());
        p.setSourceCodeUrl(req.sourceCodeUrl());
        p.setStartDate(req.startDate());
        p.setEndDate(req.endDate());
        p.setTechnologies(new ArrayList<>(req.technologies() == null ? List.of()
                : req.technologies().stream().map(String::trim).distinct().toList()));
        p.setDisplayOrder(req.displayOrder() == null ? 0 : req.displayOrder());
    }
}
