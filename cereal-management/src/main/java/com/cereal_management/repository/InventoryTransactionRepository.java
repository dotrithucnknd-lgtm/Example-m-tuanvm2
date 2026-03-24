package com.cereal_management.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.cereal_management.model.InventoryTransaction;
import com.cereal_management.dto.InventoryTransactionRowView;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {
    @Query(
            value = """
                    SELECT t.transaction_id AS transactionId,
                           t.transaction_date AS transactionDate,
                           t.transaction_type AS transactionType,
                           t.quantity AS quantity,
                           p.product_code AS productCode,
                           p.product_name AS productName,
                           b.batch_code AS batchCode,
                           u.full_name AS userFullName,
                           u.username AS username
                    FROM INVENTORY_TRANSACTION t
                    INNER JOIN INVENTORY_BATCH b ON b.batch_id = t.batch_id
                    INNER JOIN PRODUCT p ON p.product_id = b.product_id
                    INNER JOIN [USER] u ON u.user_id = t.user_id
                    ORDER BY t.transaction_date DESC, t.transaction_id DESC
                    """,
            countQuery = """
                    SELECT COUNT(1)
                    FROM INVENTORY_TRANSACTION t
                    INNER JOIN INVENTORY_BATCH b ON b.batch_id = t.batch_id
                    INNER JOIN PRODUCT p ON p.product_id = b.product_id
                    INNER JOIN [USER] u ON u.user_id = t.user_id
                    """,
            nativeQuery = true
    )
    Page<InventoryTransactionRowView> findInventoryHistory(Pageable pageable);
}
