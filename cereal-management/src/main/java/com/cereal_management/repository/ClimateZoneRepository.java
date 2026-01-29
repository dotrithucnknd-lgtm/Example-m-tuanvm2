package com.cereal_management.repository;

import com.cereal_management.model.ClimateZone;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ClimateZoneRepository extends JpaRepository<ClimateZone, Long> {
}