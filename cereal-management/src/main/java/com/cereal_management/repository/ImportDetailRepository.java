package com.cereal_management.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.cereal_management.model.ImportDetail;

public interface ImportDetailRepository
        extends JpaRepository<ImportDetail, Long> {
}
