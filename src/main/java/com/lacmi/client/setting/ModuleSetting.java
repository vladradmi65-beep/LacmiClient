package com.lacmi.client.setting;

/**
 * Base class for a user-adjustable module setting.
 *
 * Keeping settings as objects instead of hard-coded GUI switches makes it
 * possible to add new setting types without rewriting the module registry.
 */
public abstract class ModuleSetting {
    private final String id;
    private final String name;
    private final String description;
    private Runnable changeListener = () -> { };

    protected ModuleSetting(String id, String name, String description) {
        this.id = id;
        this.name = name;
        this.description = description;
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

    public final void setChangeListener(Runnable changeListener) {
        this.changeListener = changeListener == null ? () -> { } : changeListener;
    }

    protected final void notifyChanged() {
        changeListener.run();
    }

    public abstract String getDisplayValue();

    /**
     * Adjusts a setting from the GUI.
     *
     * Direction is normally -1 or 1. Boolean settings simply toggle.
     */
    public abstract void adjust(int direction);
}
