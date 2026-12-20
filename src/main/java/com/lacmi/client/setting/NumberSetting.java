package com.lacmi.client.setting;

import java.util.Locale;

/**
 * A bounded numeric setting.
 *
 * Values are rounded to the configured step so GUI clicks cannot introduce
 * values that the feature does not support.
 */
public final class NumberSetting extends ModuleSetting {
    private final double minimum;
    private final double maximum;
    private final double step;
    private double value;

    public NumberSetting(
            String id,
            String name,
            String description,
            double defaultValue,
            double minimum,
            double maximum,
            double step
    ) {
        super(id, name, description);

        if (minimum > maximum) {
            throw new IllegalArgumentException("Minimum cannot be greater than maximum.");
        }

        if (step <= 0.0D) {
            throw new IllegalArgumentException("Setting step must be positive.");
        }

        this.minimum = minimum;
        this.maximum = maximum;
        this.step = step;
        setValue(defaultValue);
    }

    public double getValue() {
        return value;
    }

    public int getIntValue() {
        return (int) Math.round(value);
    }

    public void setValue(double requestedValue) {
        double clamped = Math.max(minimum, Math.min(maximum, requestedValue));
        double stepsFromMinimum = Math.round((clamped - minimum) / step);
        double next = Math.max(minimum, Math.min(maximum, minimum + stepsFromMinimum * step));
        if (Math.abs(value - next) > 0.0000001D) {
            value = next;
            notifyChanged();
        }
    }

    @Override
    public String getDisplayValue() {
        if (Math.abs(value - Math.rint(value)) < 0.0001D) {
            return String.format(Locale.ROOT, "%.0f", value);
        }

        return String.format(Locale.ROOT, "%.1f", value);
    }

    @Override
    public void adjust(int direction) {
        if (direction == 0) {
            return;
        }

        setValue(value + (step * direction));
    }
}
