package com.cereal_management.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cereal_management.model.ExportSavedView;

public interface ExportSavedViewRepository extends JpaRepository<ExportSavedView, Long> {

    List<ExportSavedView> findByUsernameAndRoleCodeOrderByCreatedAtDesc(String username, String roleCode);

    Optional<ExportSavedView> findByIdAndUsername(Long id, String username);
}

