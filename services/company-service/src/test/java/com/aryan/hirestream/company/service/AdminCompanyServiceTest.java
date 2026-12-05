package com.aryan.hirestream.company.service;

import com.aryan.hirestream.common.enums.CompanyStatus;
import com.aryan.hirestream.common.exception.BadRequestException;
import com.aryan.hirestream.company.entity.Company;
import com.aryan.hirestream.company.repository.CompanyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static com.aryan.hirestream.common.enums.CompanyStatus.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminCompanyServiceTest {

    private Company company;
    private AdminCompanyService service;

    @BeforeEach
    void setUp() {
        CompanyRepository repo = mock(CompanyRepository.class);
        service = new AdminCompanyService(repo, new CompanyService(repo));
        company = new Company();
        company.setId(1L);
        company.setOwnerId(5L);
        company.setName("Acme");
        when(repo.findById(1L)).thenReturn(Optional.of(company));
        when(repo.save(any(Company.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private void at(CompanyStatus s) {
        company.setStatus(s);
    }

    @Test
    void verifyPendingSetsActiveAndVerifiedAt() {
        at(PENDING_VERIFICATION);
        assertThat(service.changeStatus(1L, ACTIVE).status()).isEqualTo(ACTIVE);
        assertThat(company.getVerifiedAt()).isNotNull();
    }

    @Test
    void suspendAndReactivate() {
        at(ACTIVE);
        assertThat(service.changeStatus(1L, SUSPENDED).status()).isEqualTo(SUSPENDED);
        assertThat(service.changeStatus(1L, ACTIVE).status()).isEqualTo(ACTIVE);
    }

    @Test
    void invalidTransitionsAreRejected() {
        at(PENDING_VERIFICATION);
        assertThatThrownBy(() -> service.changeStatus(1L, SUSPENDED)).isInstanceOf(BadRequestException.class);

        at(ACTIVE);
        assertThatThrownBy(() -> service.changeStatus(1L, REJECTED)).isInstanceOf(BadRequestException.class);

        at(REJECTED);
        assertThatThrownBy(() -> service.changeStatus(1L, ACTIVE)).isInstanceOf(BadRequestException.class);
    }
}
