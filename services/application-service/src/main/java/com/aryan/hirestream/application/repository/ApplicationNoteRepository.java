package com.aryan.hirestream.application.repository;

import com.aryan.hirestream.application.entity.ApplicationNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationNoteRepository extends JpaRepository<ApplicationNote, Long> {

    List<ApplicationNote> findByApplication_IdOrderByCreatedAtDesc(Long applicationId);

    long countByApplication_Id(Long applicationId);
}
