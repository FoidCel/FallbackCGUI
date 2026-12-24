package fallbackcgui.client.module.settings;

import java.util.concurrent.ThreadLocalRandom;

public class RangeSetting extends Setting<Double> {
    private double low;
    private double high;
    private final double min;
    private final double max;
    private final double increment;
    private final double defaultLow;
    private final double defaultHigh;
    private String displayCache = null;
    private double cachedLow = Double.NaN;
    private double cachedHigh = Double.NaN;

    public RangeSetting(String name, String description, double defaultLow, double defaultHigh, double min, double max, double increment) {
        super(name, description, Math.min(Math.max(Math.min(min, max), defaultLow), Math.max(Math.min(min, max), defaultHigh)));
        this.min = Math.min(min, max);
        this.max = Math.max(min, max);
        this.increment = increment;
        double l = Double.isNaN(defaultLow) ? this.min : Math.max(this.min, Math.min(this.max, defaultLow));
        double h = Double.isNaN(defaultHigh) ? this.max : Math.max(this.min, Math.min(this.max, defaultHigh));
        if (l > h) {
            double tmp = l;
            l = h;
            h = tmp;
        }
        this.low = snap(l, this.min, h, increment);
        this.high = snap(h, this.low, this.max, increment);
        this.defaultLow = this.low;
        this.defaultHigh = this.high;
    }

    private static double snap(double val, double lo, double hi, double inc) {
        if (Double.isNaN(val) || Double.isInfinite(val)) return lo;
        double clamped = Math.max(lo, Math.min(hi, val));
        double rounded = clamped;
        if (inc > 0.0) {
            double steps = Math.round((clamped - lo) / inc);
            rounded = Math.max(lo, Math.min(hi, lo + steps * inc));
        }
        return Math.round(rounded * 1000.0) / 1000.0;
    }

    public String getDisplayString() {
        if (displayCache == null || cachedLow != low || cachedHigh != high) {
            cachedLow = low;
            cachedHigh = high;
            displayCache = (Math.round(low * 100.0) / 100.0) + " - " + (Math.round(high * 100.0) / 100.0);
        }
        return displayCache;
    }

    public double getLow() {
        return low;
    }

    @Override
    public void setValue(Double value) {
        if (value == null || value.isNaN() || value.isInfinite()) return;
        setLow(value);
    }

    public void setLow(double low) {
        if (Double.isNaN(low) || Double.isInfinite(low)) return;
        this.low = snap(low, min, high, increment);
        super.setValue(this.low);
    }

    public double getHigh() {
        return high;
    }

    public void setHigh(double high) {
        if (Double.isNaN(high) || Double.isInfinite(high)) return;
        this.high = snap(high, low, max, increment);
        super.setValue(this.high);
    }

    public double getMin() {
        return min;
    }

    public double getMax() {
        return max;
    }

    public double getIncrement() {
        return increment;
    }

    public double getRandomValue() {
        if (low >= high) return low;
        return ThreadLocalRandom.current().nextDouble(low, high);
    }

    @Override
    public void reset() {
        this.low = defaultLow;
        this.high = defaultHigh;
        setValue(defaultLow);
    }
}

