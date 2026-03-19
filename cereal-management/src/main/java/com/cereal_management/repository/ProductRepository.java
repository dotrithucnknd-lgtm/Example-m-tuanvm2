package com.cereal_management.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.cereal_management.dto.InventoryListRowView;
import com.cereal_management.model.Product;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByProductId(Long productId);
    // The findById method is inherited from JpaRepository and returns Optional<Product>.
    // The previous custom declaration returning a List was incorrect and has been removed.

    List<Product> findByProductName(String productName);

    boolean existsByProductCodeIgnoreCase(String productCode);

    boolean existsByProductNameIgnoreCase(String productName);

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

    @Query("""
            SELECT p
            FROM Product p
            WHERE p.approvalStatus = 'APPROVED'
              AND (:search IS NULL OR :search = ''
                   OR LOWER(p.productCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:category IS NULL OR :category = '' OR p.category = :category)
              AND (:status IS NULL OR :status = '' OR p.status = :status)
            ORDER BY p.productName ASC
            """)
    Page<Product> searchApprovedProducts(
            @Param("search") String search,
            @Param("category") String category,
            @Param("status") String status,
            Pageable pageable
    );

    @Query("""
            SELECT new com.cereal_management.dto.InventoryListRowView(
                p.productId,
                p.productCode,
                p.productName,
                p.category,
                p.unit,
                p.origin,
                p.status,
                COALESCE(SUM(s.totalQuantity), 0),
                MAX(s.snapshotDate)
            )
            FROM Product p
            LEFT JOIN InventorySnapshot s
                ON s.productId = p.productId
                AND s.snapshotDate = (
                    SELECT MAX(s2.snapshotDate)
                    FROM InventorySnapshot s2
                    WHERE s2.productId = p.productId
                )
            WHERE (:search IS NULL OR :search = ''
                   OR LOWER(p.productCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:category IS NULL OR :category = '' OR p.category = :category)
              AND (:status IS NULL OR :status = '' OR p.status = :status)
            GROUP BY p.productId, p.productCode, p.productName, p.category, p.unit, p.origin, p.status
            """)
    Page<InventoryListRowView> searchInventoryOverview(
            String search,
            String category,
            String status,
            Pageable pageable
    );

    // Tìm sản phẩm theo trạng thái duyệt
    List<Product> findByApprovalStatus(String approvalStatus);
}
