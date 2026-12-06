package com.aryan.hirestream.resume.service;

import com.aryan.hirestream.common.enums.LanguageProficiency;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ConflictException;
import com.aryan.hirestream.resume.dto.SectionRequests.LanguageRequest;
import com.aryan.hirestream.resume.dto.SectionRequests.ProjectRequest;
import com.aryan.hirestream.resume.dto.SectionRequests.SkillRequest;
import com.aryan.hirestream.resume.entity.Resume;
import com.aryan.hirestream.resume.entity.ResumeSkill;
import com.aryan.hirestream.resume.repository.LanguageRepository;
import com.aryan.hirestream.resume.repository.ProjectRepository;
import com.aryan.hirestream.resume.repository.ResumeSkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ProjectSkillLanguageServiceTest {

    private static final Long ME = 5L;

    private ProjectRepository projectRepo;
    private ResumeSkillRepository skillRepo;
    private LanguageRepository languageRepo;
    private ProjectSkillLanguageService service;

    @BeforeEach
    void setUp() {
        ResumeService resumeService = mock(ResumeService.class);
        projectRepo = mock(ProjectRepository.class);
        skillRepo = mock(ResumeSkillRepository.class);
        languageRepo = mock(LanguageRepository.class);
        service = new ProjectSkillLanguageService(resumeService, projectRepo, skillRepo, languageRepo);
        Resume r = new Resume();
        r.setId(1L);
        r.setCandidateId(ME);
        when(resumeService.owned(ME, 1L)).thenReturn(r);
        when(projectRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(skillRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(languageRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void duplicateSkillNameIsConflict() {
        when(skillRepo.existsByResume_IdAndNameIgnoreCaseAndIdNot(eq(1L), eq("java"), anyLong())).thenReturn(true);
        assertThatThrownBy(() -> service.addSkill(ME, 1L, new SkillRequest(" java ", null, 2)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void renamingASkillToItsOwnNameIsAllowed() {
        ResumeSkill s = new ResumeSkill();
        s.setId(9L);
        s.setName("Java");
        when(skillRepo.findByIdAndResume_Id(9L, 1L)).thenReturn(Optional.of(s));
        // the uniqueness check excludes the skill itself
        when(skillRepo.existsByResume_IdAndNameIgnoreCaseAndIdNot(1L, "Java", 9L)).thenReturn(false);

        assertThat(service.updateSkill(ME, 1L, 9L, new SkillRequest("Java", null, 5)).yearsOfExperience()).isEqualTo(5);
    }

    @Test
    void duplicateLanguageIsConflict() {
        when(languageRepo.existsByResume_IdAndNameIgnoreCaseAndIdNot(eq(1L), eq("English"), anyLong())).thenReturn(true);
        assertThatThrownBy(() -> service.addLanguage(ME, 1L, new LanguageRequest("English", LanguageProficiency.NATIVE)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void projectDatesAreChecked() {
        assertThatThrownBy(() -> service.addProject(ME, 1L, new ProjectRequest("HireStream", null, null, null,
                LocalDate.of(2025, 5, 1), LocalDate.of(2025, 1, 1), null, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void skillLimit() {
        when(skillRepo.countByResume_Id(1L)).thenReturn(50L);
        assertThatThrownBy(() -> service.addSkill(ME, 1L, new SkillRequest("Go", null, null)))
                .isInstanceOf(BadRequestException.class);
    }
}
