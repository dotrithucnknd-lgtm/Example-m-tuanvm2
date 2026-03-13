package com.cereal_management.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.cereal_management.model.Setting;

@Repository
public interface SettingRepository extends JpaRepository<Setting, Long> {
}
