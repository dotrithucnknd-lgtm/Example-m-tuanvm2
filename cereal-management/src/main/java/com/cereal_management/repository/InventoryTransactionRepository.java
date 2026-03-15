package com.cereal_management.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cereal_management.model.InventoryTransaction;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {
}
