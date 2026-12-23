package fallbackcgui.client.module;

import fallbackcgui.client.module.settings.Setting;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Module {
    protected static Minecraft mc = Minecraft.getInstance();

    private final String name;
    private final String description;
    private final Category category;
    private final int defaultKey;
    private int key;
    private boolean enabled;
    private final List<Setting<?>> settings = new ArrayList<>();

    public Module(String name, String description, Category category, int defaultKey) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.defaultKey = defaultKey;
        this.key = defaultKey;
        this.enabled = false;
    }

    public void addSettings(Setting<?>... settings) {
        this.settings.addAll(List.of(settings));
    }

    public void toggle() {
        toggle(true);
    }

    public void toggle(boolean notify) {
        setEnabled(!this.enabled, notify);
    }

    public void setEnabled(boolean enabled) {
        setEnabled(enabled, false);
    }

    public void setEnabled(boolean enabled, boolean notify) {
        if (mc == null) mc = Minecraft.getInstance();
        if (this.enabled == enabled) return;
        this.enabled = enabled;

        if (notify) {
            fallbackcgui.client.utils.SoundUtil.playToggleSound(this.enabled);
        }

        if (this.enabled) {
            onEnable();
        } else {
            onDisable();
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Category getCategory() {
        return category;
    }

    public int getKey() {
        return key;
    }

    public void setKey(int key) {
        this.key = key;
    }

    public int getDefaultKey() {
        return defaultKey;
    }

    public void resetToDefaults() {
        setEnabled(false, false);
        setKey(defaultKey);
        for (Setting<?> s : settings) {
            s.reset();
        }
    }

    public List<Setting<?>> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    protected void onEnable() {}
    protected void onDisable() {}
}

