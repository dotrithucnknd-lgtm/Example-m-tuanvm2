package com.cereal_management.service;

import java.text.Normalizer;
import java.util.Locale;

public final class UnitConversion {

    private UnitConversion() {
    }

    public static int toKg(int quantity, String unit) {
        if (quantity <= 0) {
            return 0;
        }
        String normalized = normalizeUnit(unit);
        int factor = 1;
        if (normalized.contains("BAO") || normalized.contains("BAG")) {
            factor = 10;
        } else if (normalized.contains("THUNG") || normalized.contains("BOX")) {
            factor = 100;
        } else if (normalized.contains("KG") || normalized.contains("KILOGRAM")) {
            factor = 1;
        }
        long total = (long) quantity * factor;
        return total > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) total;
    }

    private static String normalizeUnit(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim().toUpperCase(Locale.ROOT);
        String noAccent = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return noAccent;
    }
}
