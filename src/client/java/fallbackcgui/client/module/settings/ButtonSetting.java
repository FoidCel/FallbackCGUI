package fallbackcgui.client.module.settings;

public class ButtonSetting extends Setting<Runnable> {
    public ButtonSetting(String name, String description, Runnable action) {
        super(name, description, action);
    }

    public void click() {
        Runnable action = getValue();
        if (action != null) {
            action.run();
        }
    }
}

