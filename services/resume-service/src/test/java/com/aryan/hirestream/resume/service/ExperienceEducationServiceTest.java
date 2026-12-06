package com.aryan.hirestream.resume.service;

import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.resume.dto.SectionRequests.EducationRequest;
import com.aryan.hirestream.resume.dto.SectionRequests.WorkExperienceRequest;
import com.aryan.hirestream.resume.entity.Resume;
import com.aryan.hirestream.resume.entity.WorkExperience;
import com.aryan.hirestream.resume.repository.EducationRepository;
import com.aryan.hirestream.resume.repository.WorkExperienceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ExperienceEducationServiceTest {

    private static final Long ME = 5L;
    private static final LocalDate START = LocalDate.of(2022, 1, 1);

    private ResumeService resumeService;
    private WorkExperienceRepository workRepo;
    private EducationRepository eduRepo;
    private ExperienceEducationService service;

    @BeforeEach
    void setUp() {
        resumeService = mock(ResumeService.class);
        workRepo = mock(WorkExperienceRepository.class);
        eduRepo = mock(EducationRepository.class);
        service = new ExperienceEducationService(resumeService, workRepo, eduRepo);
        Resume r = new Resume();
        r.setId(1L);
        r.setCandidateId(ME);
        when(resumeService.owned(ME, 1L)).thenReturn(r);
        when(workRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(eduRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private WorkExperienceRequest work(LocalDate end, boolean current, List<String> tech) {
        return new WorkExperienceRequest("Acme", "Engineer", null, null, START, end, current, null, tech, null);
    }

    @Test
    void addsWorkExperienceAndDeduplicatesTechnologies() {
        var res = service.addWork(ME, 1L, work(LocalDate.of(2023, 1, 1), false, List.of("Java", " Java", "Kafka")));
        assertThat(res.technologies()).containsExactly("Java", "Kafka");
    }

    @Test
    void endBeforeStartIsRejected() {
        assertThatThrownBy(() -> service.addWork(ME, 1L, work(LocalDate.of(2021, 1, 1), false, null)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("before startDate");
    }

    @Test
    void currentJobCannotHaveEndDate() {
        assertThatThrownBy(() -> service.addWork(ME, 1L, work(LocalDate.of(2023, 1, 1), true, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void itemFromAnotherResumeIsNotFound() {
        when(workRepo.findByIdAndResume_Id(77L, 1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.updateWork(ME, 1L, 77L, work(null, true, null)))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(workRepo, never()).save(any(WorkExperience.class));
    }

    @Test
    void sectionLimit() {
        when(eduRepo.countByResume_Id(1L)).thenReturn(30L);
        assertThatThrownBy(() -> service.addEducation(ME, 1L,
                new EducationRequest("IIT", "B.Tech", null, null, START, null, true, null, null)))
                .isInstanceOf(BadRequestException.class);
    }
}
