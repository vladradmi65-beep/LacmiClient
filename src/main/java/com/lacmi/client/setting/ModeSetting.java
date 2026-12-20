package com.lacmi.client.setting;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** A cyclic string mode setting controlled with the GUI's left/right arrows. */
public final class ModeSetting extends ModuleSetting {
    private final List<String> modes;
    private int selectedIndex;

    public ModeSetting(String id, String name, String description, String defaultMode, String... modes) {
        super(id, name, description);
        if (modes == null || modes.length == 0) {
            throw new IllegalArgumentException("A mode setting needs at least one value.");
        }
        this.modes = Arrays.stream(modes).map(value -> value.toUpperCase(Locale.ROOT)).toList();
        int defaultIndex = this.modes.indexOf(defaultMode.toUpperCase(Locale.ROOT));
        if (defaultIndex < 0) {
            throw new IllegalArgumentException("Default mode must exist in the mode list.");
        }
        selectedIndex = defaultIndex;
    }

    public String getValue() {
        return modes.get(selectedIndex);
    }

    public void setValue(String value) {
        if (value == null) return;
        int index = modes.indexOf(value.toUpperCase(Locale.ROOT));
        if (index >= 0 && selectedIndex != index) {
            selectedIndex = index;
            notifyChanged();
        }
    }

    @Override
    public String getDisplayValue() {
        String value = getValue().toLowerCase(Locale.ROOT);
        return value.substring(0, 1).toUpperCase(Locale.ROOT) + value.substring(1);
    }

    @Override
    public void adjust(int direction) {
        if (direction != 0) {
            selectedIndex = Math.floorMod(selectedIndex + Integer.signum(direction), modes.size());
            notifyChanged();
        }
    }
}
