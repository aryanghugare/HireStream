package com.aryan.hirestream.resume.mapper;

import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.resume.dto.ResumeSummary;
import com.aryan.hirestream.resume.entity.PersonalInfo;
import com.aryan.hirestream.resume.entity.Resume;

import java.util.List;

public final class ResumeMapper {

    private ResumeMapper() {
    }

    public static ResumeSummary toSummary(Resume r) {
        return new ResumeSummary(r.getId(), r.getTitle(), r.getPersonalInfo().getHeadline(), r.getTemplate(),
                r.getVisibility(), r.isDefault(), r.getUpdatedAt());
    }

    public static ResumeResponse.PersonalInfo toResponse(PersonalInfo p) {
        return new ResumeResponse.PersonalInfo(p.getFirstName(), p.getLastName(), p.getHeadline(), p.getEmail(),
                p.getPhone(), p.getCity(), p.getCountry(), p.getLinkedinUrl(), p.getGithubUrl(), p.getPortfolioUrl());
    }

    /** Sections are filled in by ResumeService once they exist. */
    public static ResumeResponse toResponse(Resume r) {
        return new ResumeResponse(r.getId(), r.getCandidateId(), r.getTitle(), r.getSummary(), r.getTemplate(),
                r.getVisibility(), r.isDefault(), toResponse(r.getPersonalInfo()),
                List.of(), List.of(), List.of(), List.of(), List.of(),
                r.getCreatedAt(), r.getUpdatedAt());
    }
}
