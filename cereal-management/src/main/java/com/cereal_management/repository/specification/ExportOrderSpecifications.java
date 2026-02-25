package com.cereal_management.repository.specification;

import org.springframework.data.jpa.domain.Specification;

import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportStatus;

public final class ExportOrderSpecifications {

    private ExportOrderSpecifications() {
    }

    public static Specification<ExportOrder> search(String keyword) {
        return (root, query, cb) -> {
            if (keyword == null || keyword.isBlank()) {
                return cb.conjunction();
            }
            String likeValue = "%" + keyword.trim().toLowerCase() + "%";
            return cb.or(
                    cb.like(cb.lower(root.get("exportCode")), likeValue),
                    cb.like(cb.lower(root.get("partnerName")), likeValue)
            );
        };
    }

    public static Specification<ExportOrder> hasStatus(ExportStatus status) {
        return (root, query, cb) -> status == null
                ? cb.conjunction()
                : cb.equal(root.get("status"), status);
    }
}
