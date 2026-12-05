package com.aryan.hirestream.company.entity;

import com.aryan.hirestream.common.enums.CompanySize;
import com.aryan.hirestream.common.enums.CompanyStatus;
import com.aryan.hirestream.common.enums.CompanyType;
import com.aryan.hirestream.common.enums.IndustryType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "companies")
@Getter
@Setter
@NoArgsConstructor
public class Company {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The employer (user id from user-service). One company per employer. */
    @Column(nullable = false, unique = true)
    private Long ownerId;

    @Column(nullable = false, unique = true, length = 150)
    private String name;

    /** URL-friendly unique name, e.g. "acme-labs". */
    @Column(nullable = false, unique = true, length = 170)
    private String slug;

    @Column(length = 200)
    private String tagline;

    @Column(columnDefinition = "text")
    private String description;

    @Column(length = 500)
    private String logoUrl;

    @Column(length = 500)
    private String coverImageUrl;

    @Column(length = 500)
    private String website;

    private String email;

    @Column(length = 20)
    private String phone;

    private Integer foundedYear;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CompanySize companySize;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CompanyType companyType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private IndustryType industryType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CompanyStatus status = CompanyStatus.PENDING_VERIFICATION;

    @Column(unique = true, length = 50)
    private String registrationNumber;

    @ElementCollection
    @CollectionTable(name = "company_social_links", joinColumns = @JoinColumn(name = "company_id"))
    private List<SocialLink> socialLinks = new ArrayList<>();

    private Instant verifiedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;
}
