package com.aryan.hirestream.resume.service;

import com.aryan.hirestream.common.enums.ResumeVisibility;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.resume.dto.ResumeRequests.ResumeRequest;
import com.aryan.hirestream.resume.entity.Resume;
import com.aryan.hirestream.resume.repository.EducationRepository;
import com.aryan.hirestream.resume.repository.LanguageRepository;
import com.aryan.hirestream.resume.repository.ProjectRepository;
import com.aryan.hirestream.resume.repository.ResumeSkillRepository;
import com.aryan.hirestream.resume.repository.ResumeRepository;
import com.aryan.hirestream.resume.repository.WorkExperienceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ResumeServiceTest {

    private static final Long ME = 5L;

    private ResumeRepository repo;
    private ResumeService service;

    @BeforeEach
    void setUp() {
        repo = mock(ResumeRepository.class);
        service = new ResumeService(repo, mock(WorkExperienceRepository.class), mock(EducationRepository.class),
                mock(ProjectRepository.class), mock(ResumeSkillRepository.class), mock(LanguageRepository.class));
        when(repo.save(any(Resume.class))).thenAnswer(inv -> inv.getArgument(0));
        when(repo.saveAndFlush(any(Resume.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private Resume resume(long id, Long owner, boolean isDefault) {
        Resume r = new Resume();
        r.setId(id);
        r.setCandidateId(owner);
        r.setTitle("R" + id);
        r.setDefault(isDefault);
        when(repo.findByIdAndActiveTrue(id)).thenReturn(Optional.of(r));
        return r;
    }

    @Test
    void firstResumeBecomesDefaultSecondDoesNot() {
        when(repo.findByCandidateIdAndActiveTrueAndIsDefaultTrue(ME)).thenReturn(Optional.empty());
        assertThat(service.create(ME, new ResumeRequest("Backend", null, null, null)).isDefault()).isTrue();

        when(repo.findByCandidateIdAndActiveTrueAndIsDefaultTrue(ME)).thenReturn(Optional.of(new Resume()));
        assertThat(service.create(ME, new ResumeRequest("Data", null, null, null)).isDefault()).isFalse();
    }

    @Test
    void limitOfTenResumes() {
        when(repo.countByCandidateIdAndActiveTrue(ME)).thenReturn(10L);
        assertThatThrownBy(() -> service.create(ME, new ResumeRequest("X", null, null, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void someoneElsesResumeLooksLikeItDoesNotExist() {
        resume(1, 99L, true);
        assertThatThrownBy(() -> service.get(ME, 1L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void makeDefaultMovesTheFlag() {
        Resume old = resume(1, ME, true);
        Resume next = resume(2, ME, false);
        when(repo.findByCandidateIdAndActiveTrueAndIsDefaultTrue(ME)).thenReturn(Optional.of(old));

        service.makeDefault(ME, 2L);

        assertThat(old.isDefault()).isFalse();
        assertThat(next.isDefault()).isTrue();
    }

    @Test
    void deletingDefaultPromotesAnotherResume() {
        Resume def = resume(1, ME, true);
        Resume other = resume(2, ME, false);
        when(repo.findByCandidateIdAndActiveTrueOrderByIsDefaultDescUpdatedAtDesc(ME)).thenReturn(List.of(other));

        service.delete(ME, 1L);

        assertThat(def.isActive()).isFalse();
        assertThat(def.isDefault()).isFalse();
        assertThat(other.isDefault()).isTrue();
    }

    @Test
    void linkOnlyGetsTokenAndLeavingItRevokesTheLink() {
        Resume r = resume(1, ME, true);
        var shared = service.update(ME, 1L, new ResumeRequest("R", null, null, ResumeVisibility.LINK_ONLY));
        assertThat(shared.shareToken()).isNotBlank();

        service.update(ME, 1L, new ResumeRequest("R", null, null, ResumeVisibility.PRIVATE));
        assertThat(r.getShareToken()).isNull();
    }

    @Test
    void privateResumeIsNotVisibleToEmployers() {
        Resume r = resume(1, ME, true);
        r.setVisibility(ResumeVisibility.PRIVATE);
        assertThatThrownBy(() -> service.viewPublic(1L)).isInstanceOf(ResourceNotFoundException.class);

        r.setVisibility(ResumeVisibility.PUBLIC);
        var seen = service.viewPublic(1L);
        assertThat(seen.id()).isEqualTo(1L);
        assertThat(seen.shareToken()).isNull();
    }

    @Test
    void internalLookupChecksTheCandidateWhenGiven() {
        resume(1, ME, true);
        assertThat(service.internalGet(1L, ME, false).candidateId()).isEqualTo(ME);
        assertThat(service.internalGet(1L, null, false).candidateId()).isEqualTo(ME);
        assertThatThrownBy(() -> service.internalGet(1L, 99L, false)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deletedResumeIsStillReadableForExistingApplications() {
        Resume deleted = new Resume();
        deleted.setId(5L);
        deleted.setCandidateId(ME);
        deleted.setTitle("Old");
        deleted.setActive(false);
        when(repo.findByIdAndActiveTrue(5L)).thenReturn(Optional.empty());
        when(repo.findById(5L)).thenReturn(Optional.of(deleted));

        assertThatThrownBy(() -> service.internalGet(5L, ME, false)).isInstanceOf(ResourceNotFoundException.class);
        assertThat(service.internalGet(5L, ME, true).id()).isEqualTo(5L);
        assertThatThrownBy(() -> service.internalGet(5L, 99L, true)).isInstanceOf(ResourceNotFoundException.class);
    }
}
