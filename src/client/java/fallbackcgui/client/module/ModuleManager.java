package fallbackcgui.client.module;

import fallbackcgui.client.module.settings.*;

import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ModuleManager {
    private final List<Module> modules = new ArrayList<>();
    private final List<Module> unmodifiableModules = Collections.unmodifiableList(modules);

    public ModuleManager() {
        modules.add(createExampleModule("Example Feature 1", "Sample module for Example 1", Category.EXAMPLE_1));
        modules.add(createExampleModule("Example Feature 2", "Sample module for Example 2", Category.EXAMPLE_2));
        modules.add(createExampleModule("Example Feature 3", "Sample module for Example 3", Category.EXAMPLE_3));
    }

    private Module createExampleModule(String name, String description, Category category) {
        Module m = new Module(name, description, category, GLFW.GLFW_KEY_UNKNOWN) {};
        m.addSettings(
            new BooleanSetting("Toggle", "Example boolean", true),
            new NumberSetting("Amount", "Example number", 50.0, 0.0, 100.0, 1.0),
            new ModeSetting("Mode", "Example mode", "Mode 1", "Mode 1", "Mode 2", "Mode 3"),
            new RangeSetting("Range", "Example range", 20.0, 80.0, 0.0, 100.0, 1.0),
            new ColorSetting("Color", "Example color", new Color(0x00, 0xE6, 0x76, 0xFF)),
            new StringSetting("Text", "Example text", "Hello"),
            new ButtonSetting("Action", "Example button", () -> {})
        );
        return m;
    }

    public void registerModule(Module module) {
        if (module != null) {
            modules.add(module);
        }
    }

    public List<Module> getModules() {
        return unmodifiableModules;
    }

    public List<Module> getModulesByCategory(Category category) {
        List<Module> result = new ArrayList<>();
        for (int i = 0; i < modules.size(); i++) {
            Module m = modules.get(i);
            if (m.getCategory() == category) {
                result.add(m);
            }
        }
        return result;
    }

    public Module getModuleByName(String name) {
        if (name == null) return null;
        for (int i = 0; i < modules.size(); i++) {
            Module m = modules.get(i);
            if (name.equalsIgnoreCase(m.getName())) {
                return m;
            }
        }
        return null;
    }
}
