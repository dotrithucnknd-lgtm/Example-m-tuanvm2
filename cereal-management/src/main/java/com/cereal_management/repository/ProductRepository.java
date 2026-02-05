package com.cereal_management.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.cereal_management.model.Product;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByProductId(Long productId);
    // The findById method is inherited from JpaRepository and returns Optional<Product>.
    // The previous custom declaration returning a List was incorrect and has been removed.

    List<Product> findByProductName(String productName);

    // Paging + search by code or name
    Page<Product> findByProductCodeContainingIgnoreCaseOrProductNameContainingIgnoreCase(
            String productCode,
            String productName,
            Pageable pageable);

    // Paging + filter combinations
    Page<Product> findByCategory(String category, Pageable pageable);

    Page<Product> findByStatus(String status, Pageable pageable);

    Page<Product> findByCategoryAndStatus(String category, String status, Pageable pageable);

    // Distinct lists for filter dropdowns
    @Query("SELECT DISTINCT p.category FROM Product p WHERE p.category IS NOT NULL")
    List<String> findDistinctCategories();

    @Query("SELECT DISTINCT p.status FROM Product p WHERE p.status IS NOT NULL")
    List<String> findDistinctStatuses();
}
