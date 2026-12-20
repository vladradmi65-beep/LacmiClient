package com.lacmi.client.core;

import com.lacmi.client.setting.ModuleSetting;
import com.lacmi.client.config.ModuleConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Describes one user-facing LacmiClient module.
 *
 * A module is marked as implemented only when it has working client logic.
 * Planned features remain visible in the Click GUI but cannot be enabled.
 */
public final class Module {
    private final String id;
    private final String name;
    private final String description;
    private final ModuleCategory category;
    private final boolean implemented;
    private final List<ModuleSetting> settings = new ArrayList<>();

    private boolean enabled;
    private int keyCode = -1;

    public Module(
            String id,
            String name,
            String description,
            ModuleCategory category,
            boolean implemented,
            boolean enabled
    ) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.implemented = implemented;
        this.enabled = implemented && enabled;
    }

    public Module addSetting(ModuleSetting setting) {
        if (setting == null) {
            throw new IllegalArgumentException("Module setting cannot be null.");
        }

        setting.setChangeListener(ModuleConfig::save);
        settings.add(setting);
        return this;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public ModuleCategory getCategory() {
        return category;
    }

    public boolean isImplemented() {
        return implemented;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getKeyCode() {
        return keyCode;
    }

    public void setKeyCode(int keyCode) {
        this.keyCode = keyCode >= 0 ? keyCode : -1;
    }

    public List<ModuleSetting> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    public void setEnabled(boolean enabled) {
        if (implemented && this.enabled != enabled) {
            this.enabled = enabled;
            ModuleConfig.save();
        }
    }

    public void toggle() {
        setEnabled(!enabled);
    }
}
