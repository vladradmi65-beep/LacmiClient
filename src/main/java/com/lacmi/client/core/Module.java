package com.lacmi.client.core;

public final class Module {
    private final String id;
    private final String name;
    private final String description;
    private final ModuleCategory category;
    private final boolean implemented;
    private boolean enabled;

    public Module(String id, String name, String description, ModuleCategory category, boolean implemented, boolean enabled) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.implemented = implemented;
        this.enabled = enabled && implemented;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public ModuleCategory getCategory() { return category; }
    public boolean isImplemented() { return implemented; }
    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean enabled) {
        if (implemented) this.enabled = enabled;
    }

    public void toggle() {
        if (implemented) enabled = !enabled;
    }
}
