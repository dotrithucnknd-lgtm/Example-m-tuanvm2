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
        return (root, query, cb) -> {
            if (status == null) {
                return cb.conjunction();
            }
            if (status == ExportStatus.APPROVED) {
                return root.get("status").in(
                        ExportStatus.APPROVED,
                        ExportStatus.READY_TO_SHIP,
                        ExportStatus.IN_TRANSIT
                );
            }
            return cb.equal(root.get("status"), status);
        };
    }
}
