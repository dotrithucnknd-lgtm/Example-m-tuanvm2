package com.cereal_management.service;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.cereal_management.model.Setting;
import com.cereal_management.repository.SettingRepository;

@Service
public class SettingService {

    private final SettingRepository settingRepository;

    public SettingService(SettingRepository settingRepository) {
        this.settingRepository = settingRepository;
    }

    public List<Setting> getAllSettings() {
        return settingRepository.findAll(Sort.by("groupName").ascending().and(Sort.by("keyName").ascending()));
    }

    public Optional<Setting> getSettingById(Long id) {
        return settingRepository.findById(id);
    }

    public Setting saveSetting(Setting setting) {
        return settingRepository.save(setting);
    }

    public void deleteSettingById(Long id) {
        settingRepository.deleteById(id);
    }

    public Optional<Integer> getActiveIntValue(String keyName) {
        return settingRepository.findByKeyNameAndStatus(keyName, "ACTIVE")
                .map(Setting::getValue)
                .flatMap(value -> {
                    try {
                        return Optional.of(Integer.parseInt(value.trim()));
                    } catch (NumberFormatException ex) {
                        return Optional.empty();
                    }
                });
    }
}
