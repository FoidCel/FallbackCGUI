package fallbackcgui.client.module;

import fallbackcgui.client.module.settings.*;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ModuleManager {
    private final List<Module> modules = new ArrayList<>();

    public ModuleManager() {
        modules.add(createExampleModule("Example Feature 1", "Sample module for Example 1", Category.EXAMPLE_1));
        modules.add(createExampleModule("Example Feature 2", "Sample module for Example 2", Category.EXAMPLE_2));
        modules.add(createExampleModule("Example Feature 3", "Sample module for Example 3", Category.EXAMPLE_3));
    }

    private Module createExampleModule(String name, String description, Category category) {
        Module m = new Module(name, description, category, 0) {};
        m.getSettings().add(new BooleanSetting("Toggle", "Example boolean", true));
        m.getSettings().add(new NumberSetting("Amount", "Example number", 50.0, 0.0, 100.0, 1.0));
        m.getSettings().add(new ModeSetting("Mode", "Example mode", "Mode 1", "Mode 1", "Mode 2", "Mode 3"));
        m.getSettings().add(new RangeSetting("Range", "Example range", 20.0, 80.0, 0.0, 100.0, 1.0));
        m.getSettings().add(new ColorSetting("Color", "Example color", new Color(0x00, 0xE6, 0x76, 0xFF)));
        m.getSettings().add(new StringSetting("Text", "Example text", "Hello"));
        m.getSettings().add(new ButtonSetting("Action", "Example button", () -> {}));
        return m;
    }

    public List<Module> getModules() {
        return modules;
    }

    public List<Module> getModulesByCategory(Category category) {
        return modules.stream()
                .filter(m -> m.getCategory() == category)
                .collect(Collectors.toList());
    }

    public Module getModuleByName(String name) {
        return modules.stream()
                .filter(m -> m.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }
}
