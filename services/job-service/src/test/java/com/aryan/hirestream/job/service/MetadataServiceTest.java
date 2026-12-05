package com.aryan.hirestream.job.service;

import com.aryan.hirestream.common.enums.SkillCategory;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ConflictException;
import com.aryan.hirestream.job.dto.MetadataRequests.CategoryRequest;
import com.aryan.hirestream.job.dto.MetadataRequests.SkillRequest;
import com.aryan.hirestream.job.entity.JobCategory;
import com.aryan.hirestream.job.entity.JobSkill;
import com.aryan.hirestream.job.repository.JobCategoryRepository;
import com.aryan.hirestream.job.repository.JobSkillRepository;
import com.aryan.hirestream.job.repository.JobTagRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MetadataServiceTest {

    private JobCategoryRepository categoryRepo;
    private JobSkillRepository skillRepo;
    private MetadataService service;

    @BeforeEach
    void setUp() {
        categoryRepo = mock(JobCategoryRepository.class);
        skillRepo = mock(JobSkillRepository.class);
        service = new MetadataService(categoryRepo, skillRepo, mock(JobTagRepository.class));
        when(categoryRepo.saveAndFlush(any(JobCategory.class))).thenAnswer(inv -> inv.getArgument(0));
        when(skillRepo.saveAndFlush(any(JobSkill.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static JobSkill skill(long id, boolean active) {
        JobSkill s = new JobSkill();
        s.setId(id);
        s.setName("S" + id);
        s.setActive(active);
        return s;
    }

    @Test
    void createCategoryGeneratesSlugAndDefaultsToActive() {
        var res = service.createCategory(new CategoryRequest(" Software Engineering ", null, null));
        assertThat(res.name()).isEqualTo("Software Engineering");
        assertThat(res.slug()).isEqualTo("software-engineering");
        assertThat(res.active()).isTrue();
    }

    @Test
    void duplicateNameIsConflict() {
        when(skillRepo.existsByNameIgnoreCase("java")).thenReturn(true);
        assertThatThrownBy(() -> service.createSkill(new SkillRequest("java", SkillCategory.PROGRAMMING_LANGUAGE, null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void deletingInUseCategoryIsConflict() {
        JobCategory c = new JobCategory();
        c.setId(1L);
        when(categoryRepo.findById(1L)).thenReturn(Optional.of(c));
        doThrow(new DataIntegrityViolationException("fk")).when(categoryRepo).flush();

        assertThatThrownBy(() -> service.deleteCategory(1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("deactivate");
    }

    @Test
    void activeSkillsRejectsUnknownOrInactiveIds() {
        when(skillRepo.findAllById(any())).thenReturn(List.of(skill(1, true), skill(2, false)));
        assertThatThrownBy(() -> service.activeSkills(List.of(1L, 2L))).isInstanceOf(BadRequestException.class);

        when(skillRepo.findAllById(any())).thenReturn(List.of(skill(1, true)));
        assertThatThrownBy(() -> service.activeSkills(List.of(1L, 99L))).isInstanceOf(BadRequestException.class);

        assertThat(service.activeSkills(List.of(1L, 1L))).hasSize(1); // duplicates collapse
    }
}
