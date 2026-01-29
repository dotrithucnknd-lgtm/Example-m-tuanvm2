package com.cereal_management.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.cereal_management.model.Product;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByProductId(Long productId);
    // The findById method is inherited from JpaRepository and returns Optional<Product>.
    // The previous custom declaration returning a List was incorrect and has been removed.

    List<Product> findByProductName(String productName);
}