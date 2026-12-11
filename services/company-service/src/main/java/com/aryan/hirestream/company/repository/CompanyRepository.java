package com.aryan.hirestream.company.repository;

import com.aryan.hirestream.common.enums.CompanyStatus;
import com.aryan.hirestream.common.enums.IndustryType;
import com.aryan.hirestream.company.entity.Company;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    Optional<Company> findByOwnerId(Long ownerId);

    boolean existsByOwnerId(Long ownerId);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    boolean existsByRegistrationNumber(String registrationNumber);

    boolean existsByRegistrationNumberAndIdNot(String registrationNumber, Long id);

    boolean existsBySlug(String slug);

    /**
     * Companies that were verified once but are not ACTIVE now (suspended, or waiting for
     * re-verification after a rename). Only verified companies can have jobs, so these are exactly
     * the companies whose jobs must be hidden.
     */
    @Query("select c.id from Company c where c.status <> :active and c.verifiedAt is not null")
    List<Long> findBlockedIds(CompanyStatus active);

    /** Optional filters: null means "don't filter". keyword matches name or tagline. */
    @Query("""
            select c from Company c
            where (:status is null or c.status = :status)
              and (:industry is null or c.industryType = :industry)
              and (:keyword is null
                   or lower(c.name) like lower(concat('%', cast(:keyword as string), '%'))
                   or lower(c.tagline) like lower(concat('%', cast(:keyword as string), '%')))
            """)
    Page<Company> search(CompanyStatus status, IndustryType industry, String keyword, Pageable pageable);
}
