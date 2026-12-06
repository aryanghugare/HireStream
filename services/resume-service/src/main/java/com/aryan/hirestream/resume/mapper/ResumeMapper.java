package com.aryan.hirestream.resume.mapper;

import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.resume.dto.ResumeSummary;
import com.aryan.hirestream.resume.entity.Education;
import com.aryan.hirestream.resume.entity.PersonalInfo;
import com.aryan.hirestream.resume.entity.Resume;
import com.aryan.hirestream.resume.entity.WorkExperience;

import java.util.List;

public final class ResumeMapper {

    private ResumeMapper() {
    }

    public static ResumeSummary toSummary(Resume r) {
        return new ResumeSummary(r.getId(), r.getTitle(), r.getPersonalInfo() == null ? null : r.getPersonalInfo().getHeadline(), r.getTemplate(),
                r.getVisibility(), r.isDefault(), r.getUpdatedAt());
    }

    /** Hibernate loads an embedded object whose columns are all null as null. */
    public static ResumeResponse.PersonalInfo toResponse(PersonalInfo p) {
        if (p == null) {
            return new ResumeResponse.PersonalInfo(null, null, null, null, null, null, null, null, null, null);
        }
        return new ResumeResponse.PersonalInfo(p.getFirstName(), p.getLastName(), p.getHeadline(), p.getEmail(),
                p.getPhone(), p.getCity(), p.getCountry(), p.getLinkedinUrl(), p.getGithubUrl(), p.getPortfolioUrl());
    }

    public static ResumeResponse.WorkExperience toResponse(WorkExperience w) {
        return new ResumeResponse.WorkExperience(w.getId(), w.getCompanyName(), w.getJobTitle(), w.getEmploymentType(),
                w.getLocation(), w.getStartDate(), w.getEndDate(), w.isCurrentJob(), w.getDescription(),
                List.copyOf(w.getTechnologies()), w.getDisplayOrder());
    }

    public static ResumeResponse.Education toResponse(Education e) {
        return new ResumeResponse.Education(e.getId(), e.getInstitutionName(), e.getDegree(), e.getFieldOfStudy(),
                e.getGrade(), e.getStartDate(), e.getEndDate(), e.isCurrent(), e.getDescription(), e.getDisplayOrder());
    }

    public static ResumeResponse toResponse(Resume r, List<ResumeResponse.WorkExperience> work,
                                            List<ResumeResponse.Education> educations) {
        return new ResumeResponse(r.getId(), r.getCandidateId(), r.getTitle(), r.getSummary(), r.getTemplate(),
                r.getVisibility(), r.isDefault(), toResponse(r.getPersonalInfo()),
                work, educations, List.of(), List.of(), List.of(),
                r.getCreatedAt(), r.getUpdatedAt());
    }
}
