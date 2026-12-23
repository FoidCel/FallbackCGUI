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

    public RangeSetting(String name, String description, double defaultLow, double defaultHigh, double min, double max, double increment) {
        super(name, description, defaultLow);
        this.min = min;
        this.max = max;
        this.low = Math.max(min, Math.min(max, defaultLow));
        this.high = Math.max(min, Math.min(max, defaultHigh));
        this.defaultLow = this.low;
        this.defaultHigh = this.high;
        this.increment = increment;
    }

    public double getLow() {
        return low;
    }

    public void setLow(double low) {
        double clamped = Math.max(min, Math.min(high, low));
        double rounded = clamped;
        if (increment > 0.0) {
            double steps = Math.round((clamped - min) / increment);
            rounded = Math.max(min, Math.min(high, min + steps * increment));
        }
        this.low = Math.round(rounded * 1000.0) / 1000.0;
        setValue(this.low);
    }

    public double getHigh() {
        return high;
    }

    public void setHigh(double high) {
        double clamped = Math.max(low, Math.min(max, high));
        double rounded = clamped;
        if (increment > 0.0) {
            double steps = Math.round((clamped - min) / increment);
            rounded = Math.max(low, Math.min(max, min + steps * increment));
        }
        this.high = Math.round(rounded * 1000.0) / 1000.0;
        setValue(this.low);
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

