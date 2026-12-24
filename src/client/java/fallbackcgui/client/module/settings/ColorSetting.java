package fallbackcgui.client.module.settings;

import java.awt.Color;

public class ColorSetting extends Setting<Color> {
    private boolean expanded = false;
    private final float[] hsbCache = new float[3];
    private boolean hsbInitialized = false;
    private String hexCache = null;
    private String alphaPctCache = null;

    public ColorSetting(String name, String description, Color defaultValue) {
        super(name, description, defaultValue != null ? defaultValue : Color.WHITE);
        syncHsbFromColor(getValue());
    }

    private void syncHsbFromColor(Color c) {
        Color safe = c != null ? c : Color.WHITE;
        Color.RGBtoHSB(safe.getRed(), safe.getGreen(), safe.getBlue(), hsbCache);
        hsbInitialized = true;
    }

    @Override
    public Color getValue() {
        Color v = super.getValue();
        return v != null ? v : Color.WHITE;
    }

    @Override
    public void setValue(Color value) {
        Color safe = value != null ? value : Color.WHITE;
        super.setValue(safe);
        syncHsbFromColor(safe);
        this.hexCache = null;
        this.alphaPctCache = null;
    }

    public int getRGB() {
        return getValue().getRGB();
    }

    public int getRed() {
        return getValue().getRed();
    }

    public int getGreen() {
        return getValue().getGreen();
    }

    public int getBlue() {
        return getValue().getBlue();
    }

    public int getAlpha() {
        return getValue().getAlpha();
    }

    public float[] getHSB() {
        if (!hsbInitialized) {
            syncHsbFromColor(getValue());
        }
        return hsbCache;
    }

    public void setFromHSB(float hue, float saturation, float brightness) {
        float h = Float.isNaN(hue) ? 0.0f : Math.max(0.0f, Math.min(1.0f, hue));
        float s = Float.isNaN(saturation) ? 0.0f : Math.max(0.0f, Math.min(1.0f, saturation));
        float b = Float.isNaN(brightness) ? 0.0f : Math.max(0.0f, Math.min(1.0f, brightness));
        int rgb = Color.HSBtoRGB(h, s, b);
        Color next = new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, getAlpha());
        super.setValue(next);
        hsbCache[0] = h;
        hsbCache[1] = s;
        hsbCache[2] = b;
        hsbInitialized = true;
        this.hexCache = null;
        this.alphaPctCache = null;
    }

    public String getHex() {
        if (hexCache == null) {
            Color c = getValue();
            hexCache = String.format("#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
        }
        return hexCache;
    }

    public String getAlphaPercentString() {
        if (alphaPctCache == null) {
            alphaPctCache = Math.round((getAlpha() / 255.0f) * 100.0f) + "%";
        }
        return alphaPctCache;
    }

    public void setFromHex(String hex) {
        try {
            if (hex.startsWith("#")) hex = hex.substring(1);
            if (hex.length() == 6) {
                int r = Integer.parseInt(hex.substring(0, 2), 16);
                int g = Integer.parseInt(hex.substring(2, 4), 16);
                int b = Integer.parseInt(hex.substring(4, 6), 16);
                setValue(new Color(r, g, b, getAlpha()));
            } else if (hex.length() == 8) {
                int a = Integer.parseInt(hex.substring(0, 2), 16);
                int r = Integer.parseInt(hex.substring(2, 4), 16);
                int g = Integer.parseInt(hex.substring(4, 6), 16);
                int b = Integer.parseInt(hex.substring(6, 8), 16);
                setValue(new Color(r, g, b, a));
            }
        } catch (Exception ignored) {
        }
    }

    public boolean isExpanded() {
        return expanded;
    }

    public void setExpanded(boolean expanded) {
        this.expanded = expanded;
    }

    public void toggleExpanded() {
        this.expanded = !this.expanded;
    }
}

