package com.aryan.hirestream.company.service;

import com.aryan.hirestream.common.dto.CompanyResponse;
import com.aryan.hirestream.common.enums.*;
import com.aryan.hirestream.common.exception.ConflictException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.company.dto.CompanyRequest;
import com.aryan.hirestream.company.entity.Company;
import com.aryan.hirestream.company.repository.CompanyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CompanyServiceTest {

    private CompanyRepository repo;
    private CompanyService service;

    @BeforeEach
    void setUp() {
        repo = mock(CompanyRepository.class);
        service = new CompanyService(repo);
        when(repo.saveAndFlush(any(Company.class))).thenAnswer(inv -> {
            Company c = inv.getArgument(0);
            if (c.getId() == null) c.setId(10L);
            return c;
        });
    }

    private static CompanyRequest req(String name, String regNo) {
        return new CompanyRequest(name, "We build", null, null, null, "https://acme.dev", null, null, 2020,
                CompanySize.SMALL, CompanyType.STARTUP, IndustryType.TECHNOLOGY, regNo,
                List.of(new CompanyRequest.SocialLinkRequest(SocialPlatform.GITHUB, "https://github.com/acme")));
    }

    @Test
    void newCompanyIsPendingWithSlugAndLinks() {
        CompanyResponse res = service.create(5L, req("  Acme Labs, Inc. ", "CIN123"));

        assertThat(res.status()).isEqualTo(CompanyStatus.PENDING_VERIFICATION);
        assertThat(res.name()).isEqualTo("Acme Labs, Inc.");
        assertThat(res.slug()).isEqualTo("acme-labs-inc");
        assertThat(res.ownerId()).isEqualTo(5L);
        assertThat(res.socialLinks()).hasSize(1);
    }

    @Test
    void slugGetsSuffixWhenTaken() {
        when(repo.existsBySlug("acme")).thenReturn(true);
        when(repo.existsBySlug("acme-2")).thenReturn(true);
        assertThat(service.uniqueSlug("Acme")).isEqualTo("acme-3");
        assertThat(com.aryan.hirestream.common.util.Slugs.slugify("Café Déjà Vu!!", "x")).isEqualTo("cafe-deja-vu");
    }

    @Test
    void oneCompanyPerEmployer() {
        when(repo.existsByOwnerId(5L)).thenReturn(true);
        assertThatThrownBy(() -> service.create(5L, req("Acme", null))).isInstanceOf(ConflictException.class);
    }

    @Test
    void duplicateNameOrRegistrationNumberIsConflict() {
        when(repo.existsByNameIgnoreCase("acme")).thenReturn(true);
        assertThatThrownBy(() -> service.create(5L, req("acme", null))).isInstanceOf(ConflictException.class);

        when(repo.existsByRegistrationNumber("CIN1")).thenReturn(true);
        assertThatThrownBy(() -> service.create(6L, req("Other", "CIN1"))).isInstanceOf(ConflictException.class);
    }

    @Test
    void pendingCompanyHiddenFromOthersButVisibleToOwner() {
        Company c = new Company();
        c.setId(10L);
        c.setOwnerId(5L);
        c.setName("Acme");
        c.setStatus(CompanyStatus.PENDING_VERIFICATION);
        when(repo.findById(10L)).thenReturn(Optional.of(c));

        assertThat(service.getVisible(10L, 5L).name()).isEqualTo("Acme");
        assertThatThrownBy(() -> service.getVisible(10L, 99L)).isInstanceOf(ResourceNotFoundException.class);

        c.setStatus(CompanyStatus.ACTIVE);
        assertThat(service.getVisible(10L, 99L).name()).isEqualTo("Acme");
    }

    @Test
    void renamingAVerifiedCompanySendsItBackForVerification() {
        Company c = new Company();
        c.setId(10L);
        c.setOwnerId(5L);
        c.setName("Acme");
        c.setStatus(CompanyStatus.ACTIVE);
        when(repo.findByOwnerId(5L)).thenReturn(Optional.of(c));
        when(repo.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.updateMine(5L, req("ACME", null)).status()).isEqualTo(CompanyStatus.ACTIVE);   // same name
        assertThat(service.updateMine(5L, req("Google", null)).status()).isEqualTo(CompanyStatus.PENDING_VERIFICATION);
    }
}
