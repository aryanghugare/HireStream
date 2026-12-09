package com.aryan.hirestream.application.repository;

import com.aryan.hirestream.application.entity.Application;
import com.aryan.hirestream.common.enums.AiShortlistStatus;
import com.aryan.hirestream.common.enums.ApplicationStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class ApplicationSpecifications {

    private ApplicationSpecifications() {
    }

    /** Applications to the employer's own jobs; the other filters are optional. */
    public static Specification<Application> receivedBy(Long employerId, Long jobId, ApplicationStatus status, Boolean starred,
                                                         AiShortlistStatus aiStatus) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("employerId"), employerId));
            if (jobId != null) p.add(cb.equal(root.get("jobId"), jobId));
            if (status != null) p.add(cb.equal(root.get("status"), status));
            if (starred != null) p.add(cb.equal(root.get("starred"), starred));
            if (aiStatus != null) p.add(cb.equal(root.get("aiShortlistStatus"), aiStatus));
            return cb.and(p.toArray(Predicate[]::new));
        };
    }
}
