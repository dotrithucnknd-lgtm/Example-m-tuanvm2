package com.cereal_management.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cereal_management.model.Partner;

public interface PartnerRepository extends JpaRepository<Partner, Long> {

    List<Partner> findByStatusIgnoreCaseOrderByPartnerNameAsc(String status);
}
