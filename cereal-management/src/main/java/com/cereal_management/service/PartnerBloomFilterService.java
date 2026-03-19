package com.cereal_management.service;

import com.cereal_management.model.Partner;
import com.cereal_management.repository.PartnerRepository;
import com.cereal_management.util.BloomFilter;
import java.text.Normalizer;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

@Service
public class PartnerBloomFilterService {
    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");
    private static final Pattern NON_ALNUM = Pattern.compile("[^\\p{Alnum}]+");

    private final PartnerRepository partnerRepository;

    public PartnerBloomFilterService(PartnerRepository partnerRepository) {
        this.partnerRepository = partnerRepository;
    }

    public boolean isValidPartnerName(String input) {
        String normalized = normalize(input);
        if (normalized == null) {
            return false;
        }

        Set<String> eligiblePartnerNames = loadEligiblePartnerNames();
        if (eligiblePartnerNames.isEmpty()) {
            return false;
        }

        BloomFilter bloomFilter = BloomFilter.create(eligiblePartnerNames.size(), 0.01);
        for (String partnerName : eligiblePartnerNames) {
            bloomFilter.add(partnerName);
        }

        if (!bloomFilter.mightContain(normalized)) {
            return false;
        }
        return eligiblePartnerNames.contains(normalized);
    }

    public void validatePartnerName(String input) {
        if (!isValidPartnerName(input)) {
            throw new IllegalArgumentException("Nha cung cap khong hop le hoac khong con hoat dong.");
        }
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

    private Set<String> loadEligiblePartnerNames() {
        List<Partner> partners = partnerRepository.findByStatusIgnoreCaseOrderByPartnerNameAsc("ACTIVE");
        if (partners == null || partners.isEmpty()) {
            partners = partnerRepository.findAll();
        }
        if (partners == null || partners.isEmpty()) {
            return Collections.emptySet();
        }

        Set<String> normalizedPartners = new HashSet<>();
        for (Partner partner : partners) {
            if (partner == null) {
                continue;
            }
            String normalized = normalize(partner.getPartnerName());
            if (normalized != null) {
                normalizedPartners.add(normalized);
            }
        }
        return normalizedPartners;
    }
}
