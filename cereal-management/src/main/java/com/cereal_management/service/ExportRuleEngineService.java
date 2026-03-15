package com.cereal_management.service;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportOrderItem;

@Service
public class ExportRuleEngineService {

    private static final Set<String> HIGH_CONTROL_COUNTRIES = Set.of("US", "GB", "JP", "KR", "DE");
    private static final Set<String> SANCTIONED_COUNTRIES = Set.of("IR", "KP", "SY", "CU");
    private static final Set<String> LICENSE_INCOTERMS = Set.of("EXW", "CIF", "CIP");
    private static final Set<String> LICENSE_MODES = Set.of("AIR", "SEA");

    public ExportCheckPlan buildPlan(ExportOrder order, List<ExportOrderItem> items) {
        String country = normalize(order.getDestinationCountry());
        String mode = normalize(order.getTransportMode());
        String incoterm = normalize(order.getIncoterm());

        boolean sanctionsEnabled = true;
        boolean licenseEnabled = shouldRunLicense(country, mode, incoterm, items);
        boolean customsEnabled = !"VN".equals(country);

        return new ExportCheckPlan(sanctionsEnabled, licenseEnabled, customsEnabled);
    }

    public boolean sanctionsFailed(ExportOrder order) {
        String country = normalize(order.getDestinationCountry());
        if (SANCTIONED_COUNTRIES.contains(country)) {
            return true;
        }
        String partner = order.getPartnerName() == null ? "" : order.getPartnerName().toLowerCase(Locale.ROOT);
        return partner.contains("sanction")
                || partner.contains("blacklist")
                || partner.contains("blocked");
    }

    public boolean licenseFailed(ExportOrder order, List<ExportOrderItem> items) {
        String country = normalize(order.getDestinationCountry());
        boolean eccnRequired = HIGH_CONTROL_COUNTRIES.contains(country);
        for (ExportOrderItem item : items) {
            if (isBlank(item.getHsCode())) {
                return true;
            }
            if (eccnRequired && isBlank(item.getEccnCode())) {
                return true;
            }
        }
        return false;
    }

    private boolean shouldRunLicense(String country, String mode, String incoterm, List<ExportOrderItem> items) {
        if (HIGH_CONTROL_COUNTRIES.contains(country)) {
            return true;
        }
        if (LICENSE_INCOTERMS.contains(incoterm) || LICENSE_MODES.contains(mode)) {
            return true;
        }
        return items.stream().anyMatch(item -> !isBlank(item.getEccnCode()));
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

