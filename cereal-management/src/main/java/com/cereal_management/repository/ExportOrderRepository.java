package com.cereal_management.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.cereal_management.model.ExportOrder;

@Repository
public interface ExportOrderRepository extends JpaRepository<ExportOrder, Long>, JpaSpecificationExecutor<ExportOrder> {
}
