package com.cereal_management.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;


@Controller
@PreAuthorize("hasRole('ADMIN')")
public class SettingsController {
    private static final List<SettingView> DEMO_SETTINGS = List.of(
            new SettingView(1L, "Inventory", "inventory.low.threshold", "200", "NUMBER", "ACTIVE", "Low stock threshold"),
            new SettingView(2L, "Inventory", "fefo.warning.days", "14", "NUMBER", "ACTIVE", "Warn before expiry"),
            new SettingView(3L, "Weather", "humidity.max", "75", "NUMBER", "ACTIVE", "Humidity alert max"),
            new SettingView(4L, "Notification", "task.default_due_days", "3", "NUMBER", "ACTIVE", "Default task due days")
    );

    @GetMapping("/settings")
    public String getSettingsPage(Model model) {
        model.addAttribute("settings", DEMO_SETTINGS);
        return "setting-list";
    }

    @GetMapping("/settings/create")
    public String createSettingPage(Model model) {
        model.addAttribute("isCreate", true);
        model.addAttribute("setting", new SettingView(null, "Inventory", "", "", "TEXT", "ACTIVE", ""));
        return "setting-detail";
    }

    @GetMapping("/settings/{id}")
    public String editSettingPage(@PathVariable Long id, Model model) {
        SettingView setting = DEMO_SETTINGS.stream()
                .filter(item -> item.getId().equals(id))
                .findFirst()
                .orElse(new SettingView(id, "Inventory", "", "", "TEXT", "ACTIVE", ""));
        model.addAttribute("isCreate", false);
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
        redirectAttributes.addFlashAttribute("successMessage", "Setting created (demo mode): " + keyName);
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
        redirectAttributes.addFlashAttribute("successMessage", "Setting updated (demo mode): #" + id);
        return "redirect:/settings";
    }

    public static class SettingView {
        private final Long id;
        private final String groupName;
        private final String keyName;
        private final String value;
        private final String dataType;
        private final String status;
        private final String description;

        public SettingView(Long id, String groupName, String keyName, String value, String dataType, String status, String description) {
            this.id = id;
            this.groupName = groupName;
            this.keyName = keyName;
            this.value = value;
            this.dataType = dataType;
            this.status = status;
            this.description = description;
        }

        public Long getId() {
            return id;
        }

        public String getGroupName() {
            return groupName;
        }

        public String getKeyName() {
            return keyName;
        }

        public String getValue() {
            return value;
        }

        public String getDataType() {
            return dataType;
        }

        public String getStatus() {
            return status;
        }

        public String getDescription() {
            return description;
        }
    }
}
