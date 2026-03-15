package com.cereal_management.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cereal_management.model.ExportReservation;

public interface ExportReservationRepository extends JpaRepository<ExportReservation, Long> {
    List<ExportReservation> findByExportOrderId(Long exportOrderId);

    boolean existsByExportOrderId(Long exportOrderId);

    void deleteByExportOrderId(Long exportOrderId);
}
