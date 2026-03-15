package com.cereal_management.service;

import com.cereal_management.util.BloomFilter;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

@Service
public class CountryService {
    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");
    private static final Pattern NON_ALNUM = Pattern.compile("[^\\p{Alnum}]+");

    private final BloomFilter bloomFilter;
    private final Set<String> normalizedCountries;
    private final List<String> displayCountries;

    public CountryService() {
        Locale viLocale = new Locale("vi");
        Set<String> normalized = new HashSet<>();
        List<String> display = new ArrayList<>();

        for (String code : Locale.getISOCountries()) {
            Locale locale = new Locale("", code);
            String englishName = locale.getDisplayCountry(Locale.ENGLISH);
            String vietnameseName = locale.getDisplayCountry(viLocale);

            addNormalized(normalized, englishName);
            addNormalized(normalized, vietnameseName);

            String displayName = (vietnameseName != null && !vietnameseName.isBlank())
                    ? vietnameseName
                    : englishName;
            if (displayName != null && !displayName.isBlank()) {
                display.add(displayName.trim());
            }
        }

        displayCountries = display.stream()
                .filter(value -> !value.isBlank())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();

        BloomFilter filter = BloomFilter.create(normalized.size(), 0.01);
        for (String value : normalized) {
            filter.add(value);
        }

        this.bloomFilter = filter;
        this.normalizedCountries = Collections.unmodifiableSet(normalized);
    }

    public boolean isValidCountry(String input) {
        String normalized = normalize(input);
        if (normalized == null) {
            return false;
        }
        if (!bloomFilter.mightContain(normalized)) {
            return false;
        }
        return normalizedCountries.contains(normalized);
    }

    public List<String> getDisplayCountries() {
        return displayCountries;
    }

    public String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        String decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD);
        String withoutDiacritics = DIACRITICS.matcher(decomposed).replaceAll("");
        String normalized = NON_ALNUM.matcher(withoutDiacritics).replaceAll(" ").trim();
        normalized = normalized.replaceAll("\\s+", " ");
        return normalized.isEmpty() ? null : normalized;
    }

    private void addNormalized(Set<String> target, String value) {
        String normalized = normalize(value);
        if (normalized != null) {
            target.add(normalized);
        }
    }
}
