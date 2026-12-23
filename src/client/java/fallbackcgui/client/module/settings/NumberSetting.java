package fallbackcgui.client.module.settings;

public class NumberSetting extends Setting<Double> {
    private double min;
    private double max;
    private final double increment;

    public NumberSetting(String name, String description, double defaultValue, double min, double max, double increment) {
        super(name, description, defaultValue);
        this.min = min;
        this.max = max;
        this.increment = increment;
    }

    public double getMin() {
        return min;
    }

    public void setMin(double min) {
        this.min = min;
        if (getValue() != null && getValue() < min) {
            setValue(min);
        }
    }

    public double getMax() {
        return max;
    }

    public void setMax(double max) {
        this.max = max;
        if (getValue() != null && getValue() > max) {
            setValue(max);
        }
    }

    public double getIncrement() {
        return increment;
    }

    @Override
    public void setValue(Double value) {
        double clamped = Math.max(min, Math.min(max, value));
        double rounded = clamped;
        if (increment > 0.0) {
            double steps = Math.round((clamped - min) / increment);
            rounded = Math.max(min, Math.min(max, min + steps * increment));
        }
        rounded = Math.round(rounded * 1000.0) / 1000.0;
        super.setValue(rounded);
    }
}

