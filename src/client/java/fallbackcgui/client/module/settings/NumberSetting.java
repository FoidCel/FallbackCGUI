package fallbackcgui.client.module.settings;

public class NumberSetting extends Setting<Double> {
    private double min;
    private double max;
    private final double increment;
    private String displayCache = null;
    private Double cachedVal = null;

    public NumberSetting(String name, String description, double defaultValue, double min, double max, double increment) {
        super(name, description, snapValue(defaultValue, Math.min(safeFinite(min, 0.0), safeFinite(max, 100.0)), Math.max(safeFinite(min, 0.0), safeFinite(max, 100.0)), safeFinite(increment, 0.0)));
        double lo = safeFinite(min, 0.0);
        double hi = safeFinite(max, 100.0);
        this.min = Math.min(lo, hi);
        this.max = Math.max(lo, hi);
        this.increment = Math.max(0.0, safeFinite(increment, 0.0));
    }

    private static double safeFinite(double v, double fallback) {
        return Double.isFinite(v) ? v : fallback;
    }

    private static double snapValue(double value, double min, double max, double increment) {
        if (Double.isNaN(value) || Double.isInfinite(value)) value = min;
        double clamped = Math.max(min, Math.min(max, value));
        double rounded = clamped;
        if (increment > 0.0) {
            double steps = Math.round((clamped - min) / increment);
            rounded = Math.max(min, Math.min(max, min + steps * increment));
        }
        return Math.round(rounded * 1000.0) / 1000.0;
    }

    public String getDisplayString() {
        Double v = getValue();
        double val = (v != null && !v.isNaN() && !v.isInfinite()) ? v : min;
        if (displayCache == null || cachedVal == null || Double.compare(val, cachedVal) != 0) {
            cachedVal = val;
            displayCache = String.valueOf(Math.round(val * 100.0) / 100.0);
        }
        return displayCache;
    }

    public double getMin() {
        return min;
    }

    public void setMin(double min) {
        this.min = Math.min(min, this.max);
        if (getValue() != null && getValue() < this.min) {
            setValue(this.min);
        }
    }

    public double getMax() {
        return max;
    }

    public void setMax(double max) {
        this.max = Math.max(max, this.min);
        if (getValue() != null && getValue() > this.max) {
            setValue(this.max);
        }
    }

    public double getIncrement() {
        return increment;
    }

    @Override
    public void setValue(Double value) {
        if (value == null || value.isNaN() || value.isInfinite()) return;
        super.setValue(snapValue(value, min, max, increment));
    }
}

