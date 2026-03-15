package com.cereal_management.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cereal_management.model.Setting;
import com.cereal_management.service.SettingService;

@Controller
@PreAuthorize("hasRole('ADMIN')")
public class SettingsController {
    private final SettingService settingService;

    public SettingsController(SettingService settingService) {
        this.settingService = settingService;
    }

    @GetMapping("/settings")
    public String getSettingsPage(Model model) {
        model.addAttribute("settings", settingService.getAllSettings());
        return "setting-list";
    }

    @GetMapping("/settings/create")
    public String createSettingPage(Model model) {
        model.addAttribute("isCreate", true);
        model.addAttribute("isReadOnly", false);
        Setting setting = new Setting();
        setting.setGroupName("Inventory");
        setting.setDataType("TEXT");
        setting.setStatus("ACTIVE");
        model.addAttribute("setting", setting);
        return "setting-detail";
    }

    @GetMapping("/settings/{id}")
    public String editSettingPage(@PathVariable Long id, Model model) {
        Setting setting = settingService.getSettingById(id).orElse(null);
        if (setting == null) {
            return "redirect:/settings";
        }
        model.addAttribute("isCreate", false);
        model.addAttribute("isReadOnly", false);
        model.addAttribute("setting", setting);
        return "setting-detail";
    }

    @GetMapping("/settings/{id}/view")
    public String viewSettingPage(@PathVariable Long id, Model model) {
        Setting setting = settingService.getSettingById(id).orElse(null);
        if (setting == null) {
            return "redirect:/settings";
        }
        model.addAttribute("isCreate", false);
        model.addAttribute("isReadOnly", true);
        model.addAttribute("setting", setting);
        return "setting-detail";
    }

    @PostMapping("/settings/create")
    public String createSetting(
            @RequestParam String groupName,
            @RequestParam String keyName,
            @RequestParam String value,
            @RequestParam String dataType,
            @RequestParam String status,
            @RequestParam(required = false) String description,
            RedirectAttributes redirectAttributes
    ) {
        Setting setting = new Setting();
        setting.setGroupName(groupName);
        setting.setKeyName(keyName);
        setting.setValue(value);
        setting.setDataType(dataType);
        setting.setStatus(status);
        setting.setDescription(description);
        settingService.saveSetting(setting);
        redirectAttributes.addFlashAttribute("successMessage", "Setting created: " + keyName);
        return "redirect:/settings";
    }

    @PostMapping("/settings/{id}")
    public String updateSetting(
            @PathVariable Long id,
            @RequestParam String groupName,
            @RequestParam String keyName,
            @RequestParam String value,
            @RequestParam String dataType,
            @RequestParam String status,
            @RequestParam(required = false) String description,
            RedirectAttributes redirectAttributes
    ) {
        Setting existing = settingService.getSettingById(id).orElse(null);
        if (existing == null) {
            redirectAttributes.addFlashAttribute("successMessage", "Setting not found: #" + id);
            return "redirect:/settings";
        }
        existing.setGroupName(groupName);
        existing.setKeyName(keyName);
        existing.setValue(value);
        existing.setDataType(dataType);
        existing.setStatus(status);
        existing.setDescription(description);
        settingService.saveSetting(existing);
        redirectAttributes.addFlashAttribute("successMessage", "Setting updated: #" + id);
        return "redirect:/settings";
    }

    @PostMapping("/settings/{id}/delete")
    public String deleteSetting(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        if (settingService.getSettingById(id).isPresent()) {
            settingService.deleteSettingById(id);
            redirectAttributes.addFlashAttribute("successMessage", "Setting deleted: #" + id);
        } else {
            redirectAttributes.addFlashAttribute("successMessage", "Setting not found: #" + id);
        }
        return "redirect:/settings";
    }
}
