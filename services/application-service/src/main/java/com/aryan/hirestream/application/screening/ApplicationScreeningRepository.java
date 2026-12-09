package com.aryan.hirestream.application.screening;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ApplicationScreeningRepository extends JpaRepository<ApplicationScreening, Long> {

    Optional<ApplicationScreening> findByApplicationId(Long applicationId);
}
