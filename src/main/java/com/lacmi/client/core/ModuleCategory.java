package com.lacmi.client.core;

public enum ModuleCategory {
    RENDER("Render"),
    MISC("Misc"),
    COMBAT("Combat"),
    PLAYER("Player"),
    PVE("PVE");

    private final String displayName;

    ModuleCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
