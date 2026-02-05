package com.cereal_management.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.cereal_management.model.WeatherData;

@Repository
public interface WeatherDataRepository extends JpaRepository<WeatherData, Long> {
    
    Optional<WeatherData> findFirstByClimateZoneIdOrderByRecordedAtDesc(Long climateZoneId);
    
    List<WeatherData> findByClimateZoneIdAndRecordedAtBetween(
        Long climateZoneId, 
        LocalDateTime start, 
        LocalDateTime end
    );
    
    List<WeatherData> findByRecordedAtAfter(LocalDateTime after);
}
