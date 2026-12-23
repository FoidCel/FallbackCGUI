package fallbackcgui.client.module.settings;

import java.util.List;

public class ModeSetting extends Setting<String> {
    private final List<String> modes;

    public ModeSetting(String name, String description, String defaultValue, String... modes) {
        super(name, description, defaultValue);
        this.modes = List.of(modes);
    }

    public List<String> getModes() {
        return modes;
    }

    public void cycle() {
        if (modes.isEmpty()) return;
        int index = modes.indexOf(getValue());
        int next = (index + 1) % modes.size();
        setValue(modes.get(next));
    }
}

