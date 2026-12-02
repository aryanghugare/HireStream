package com.aryan.hirestream.user.repository;

import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.enums.UserStatus;
import com.aryan.hirestream.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    /** Admin list: each filter is optional (null = don't filter on it). */
    @Query("""
            select u from User u
            where (:role is null or u.role = :role)
              and (:status is null or u.status = :status)
            """)
    Page<User> search(UserRole role, UserStatus status, Pageable pageable);
}
