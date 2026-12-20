package com.lacmi.client.setting;

/**
 * A simple on/off setting used by modules.
 */
public final class BooleanSetting extends ModuleSetting {
    private boolean value;

    public BooleanSetting(String id, String name, String description, boolean defaultValue) {
        super(id, name, description);
        this.value = defaultValue;
    }

    public boolean getValue() {
        return value;
    }

    public void setValue(boolean value) {
        if (this.value != value) {
            this.value = value;
            notifyChanged();
        }
    }

    public void toggle() {
        setValue(!value);
    }

    @Override
    public String getDisplayValue() {
        return value ? "ON" : "OFF";
    }

    @Override
    public void adjust(int direction) {
        toggle();
    }
}
