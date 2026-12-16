package com.aryan.hirestream.job.service;

import com.aryan.hirestream.common.dto.JobCategoryResponse;
import com.aryan.hirestream.common.dto.JobSkillResponse;
import com.aryan.hirestream.common.dto.JobTagResponse;
import com.aryan.hirestream.common.enums.SkillCategory;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.common.exception.ConflictException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.common.util.Slugs;
import com.aryan.hirestream.job.config.CacheConfig;
import com.aryan.hirestream.job.dto.MetadataRequests.CategoryRequest;
import com.aryan.hirestream.job.dto.MetadataRequests.SkillRequest;
import com.aryan.hirestream.job.dto.MetadataRequests.TagRequest;
import com.aryan.hirestream.job.entity.JobCategory;
import com.aryan.hirestream.job.entity.JobSkill;
import com.aryan.hirestream.job.entity.JobTag;
import com.aryan.hirestream.job.mapper.MetadataMapper;
import com.aryan.hirestream.job.repository.JobCategoryRepository;
import com.aryan.hirestream.job.repository.JobSkillRepository;
import com.aryan.hirestream.job.repository.JobTagRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Categories, skills and tags. Users read active items; only admins create/update/delete.
 * The lists are cached in Redis; any change clears that list's cache (after the transaction commits).
 */
@Service
@RequiredArgsConstructor
public class MetadataService {

    private final JobCategoryRepository categoryRepo;
    private final JobSkillRepository skillRepo;
    private final JobTagRepository tagRepo;

    // ---------- categories ----------

    @Cacheable(cacheNames = CacheConfig.CATEGORIES, key = "#includeInactive")
    @Transactional(readOnly = true)
    public List<JobCategoryResponse> categories(boolean includeInactive) {
        return (includeInactive ? categoryRepo.findAllByOrderByNameAsc() : categoryRepo.findByActiveTrueOrderByNameAsc())
                .stream().map(MetadataMapper::toResponse).toList();
    }

    @CacheEvict(cacheNames = CacheConfig.CATEGORIES, allEntries = true)
    @Transactional
    public JobCategoryResponse createCategory(CategoryRequest req) {
        String name = req.name().trim();
        if (categoryRepo.existsByNameIgnoreCase(name)) throw new ConflictException("Category already exists: " + name);
        JobCategory c = new JobCategory();
        c.setName(name);
        c.setSlug(Slugs.unique(name, "category", categoryRepo::existsBySlug));
        c.setDescription(req.description());
        c.setActive(req.active() == null || req.active());
        return MetadataMapper.toResponse(save(categoryRepo, c));
    }

    @CacheEvict(cacheNames = CacheConfig.CATEGORIES, allEntries = true)
    @Transactional
    public JobCategoryResponse updateCategory(Long id, CategoryRequest req) {
        JobCategory c = category(id);
        String name = req.name().trim();
        if (categoryRepo.existsByNameIgnoreCaseAndIdNot(name, id)) throw new ConflictException("Category already exists: " + name);
        if (!c.getName().equalsIgnoreCase(name)) c.setSlug(Slugs.unique(name, "category", categoryRepo::existsBySlug));
        c.setName(name);
        c.setDescription(req.description());
        if (req.active() != null) c.setActive(req.active());
        return MetadataMapper.toResponse(save(categoryRepo, c));
    }

    @CacheEvict(cacheNames = CacheConfig.CATEGORIES, allEntries = true)
    @Transactional
    public void deleteCategory(Long id) {
        delete(categoryRepo, category(id));
    }

    public JobCategory category(Long id) {
        return categoryRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category not found with id " + id));
    }

    // ---------- skills ----------

    @Cacheable(cacheNames = CacheConfig.SKILLS, key = "(#category == null ? 'ALL' : #category.name()) + ':' + #includeInactive")
    @Transactional(readOnly = true)
    public List<JobSkillResponse> skills(SkillCategory category, boolean includeInactive) {
        List<JobSkill> skills;
        if (includeInactive) skills = skillRepo.findAllByOrderByNameAsc();
        else if (category != null) skills = skillRepo.findByActiveTrueAndCategoryOrderByNameAsc(category);
        else skills = skillRepo.findByActiveTrueOrderByNameAsc();
        return skills.stream().map(MetadataMapper::toResponse).toList();
    }

    @CacheEvict(cacheNames = CacheConfig.SKILLS, allEntries = true)
    @Transactional
    public JobSkillResponse createSkill(SkillRequest req) {
        String name = req.name().trim();
        if (skillRepo.existsByNameIgnoreCase(name)) throw new ConflictException("Skill already exists: " + name);
        JobSkill s = new JobSkill();
        s.setName(name);
        s.setSlug(Slugs.unique(name, "skill", skillRepo::existsBySlug));
        s.setCategory(req.category() == null ? SkillCategory.OTHER : req.category());
        s.setActive(req.active() == null || req.active());
        return MetadataMapper.toResponse(save(skillRepo, s));
    }

    @CacheEvict(cacheNames = CacheConfig.SKILLS, allEntries = true)
    @Transactional
    public JobSkillResponse updateSkill(Long id, SkillRequest req) {
        JobSkill s = skillRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Skill not found with id " + id));
        String name = req.name().trim();
        if (skillRepo.existsByNameIgnoreCaseAndIdNot(name, id)) throw new ConflictException("Skill already exists: " + name);
        if (!s.getName().equalsIgnoreCase(name)) s.setSlug(Slugs.unique(name, "skill", skillRepo::existsBySlug));
        s.setName(name);
        if (req.category() != null) s.setCategory(req.category());
        if (req.active() != null) s.setActive(req.active());
        return MetadataMapper.toResponse(save(skillRepo, s));
    }

    @CacheEvict(cacheNames = CacheConfig.SKILLS, allEntries = true)
    @Transactional
    public void deleteSkill(Long id) {
        delete(skillRepo, skillRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Skill not found with id " + id)));
    }

    // ---------- tags ----------

    @Cacheable(cacheNames = CacheConfig.TAGS, key = "'all'")
    @Transactional(readOnly = true)
    public List<JobTagResponse> tags() {
        return tagRepo.findAllByOrderByNameAsc().stream().map(MetadataMapper::toResponse).toList();
    }

    @CacheEvict(cacheNames = CacheConfig.TAGS, allEntries = true)
    @Transactional
    public JobTagResponse createTag(TagRequest req) {
        String name = req.name().trim();
        if (tagRepo.existsByNameIgnoreCase(name)) throw new ConflictException("Tag already exists: " + name);
        JobTag t = new JobTag();
        t.setName(name);
        t.setSlug(Slugs.unique(name, "tag", tagRepo::existsBySlug));
        return MetadataMapper.toResponse(save(tagRepo, t));
    }

    @CacheEvict(cacheNames = CacheConfig.TAGS, allEntries = true)
    @Transactional
    public JobTagResponse updateTag(Long id, TagRequest req) {
        JobTag t = tagRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Tag not found with id " + id));
        String name = req.name().trim();
        if (tagRepo.existsByNameIgnoreCaseAndIdNot(name, id)) throw new ConflictException("Tag already exists: " + name);
        if (!t.getName().equalsIgnoreCase(name)) t.setSlug(Slugs.unique(name, "tag", tagRepo::existsBySlug));
        t.setName(name);
        return MetadataMapper.toResponse(save(tagRepo, t));
    }

    @CacheEvict(cacheNames = CacheConfig.TAGS, allEntries = true)
    @Transactional
    public void deleteTag(Long id) {
        delete(tagRepo, tagRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Tag not found with id " + id)));
    }

    // ---------- used by job postings ----------

    /** Loads exactly these skills; unknown or inactive ids are a 400 (not silently dropped). */
    public Set<JobSkill> activeSkills(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) return new HashSet<>();
        Set<Long> unique = new HashSet<>(ids);
        List<JobSkill> found = skillRepo.findAllById(unique).stream().filter(JobSkill::isActive).toList();
        if (found.size() != unique.size()) throw new BadRequestException("Unknown or inactive skill id(s): " + unique);
        return new HashSet<>(found);
    }

    public Set<JobTag> tagsByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) return new HashSet<>();
        Set<Long> unique = new HashSet<>(ids);
        List<JobTag> found = tagRepo.findAllById(unique);
        if (found.size() != unique.size()) throw new BadRequestException("Unknown tag id(s): " + unique);
        return new HashSet<>(found);
    }

    // ---------- helpers ----------

    private static <T> T save(JpaRepository<T, Long> repo, T entity) {
        try {
            return repo.saveAndFlush(entity);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Name or slug already in use");
        }
    }

    /** A category/skill/tag used by jobs can't be deleted (FK); deactivate it instead. */
    private static <T> void delete(JpaRepository<T, Long> repo, T entity) {
        try {
            repo.delete(entity);
            repo.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("It is used by existing jobs; deactivate it instead of deleting");
        }
    }
}
