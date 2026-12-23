package fallbackcgui.client.module.settings;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

public class KeySetting extends Setting<Integer> {
    private String keyNameCache = null;
    private String bracketCache = null;

    public KeySetting(String name, String description, int defaultKey) {
        super(name, description, defaultKey);
    }

    @Override
    public void setValue(Integer value) {
        super.setValue(value);
        this.keyNameCache = null;
        this.bracketCache = null;
    }

    public int getKey() {
        return getValue() != null ? getValue() : GLFW.GLFW_KEY_UNKNOWN;
    }

    public void setKey(int key) {
        setValue(key);
    }

    public String getKeyName() {
        if (keyNameCache == null) {
            keyNameCache = getKeyName(getKey());
        }
        return keyNameCache;
    }

    public String getBracketKeyName() {
        if (bracketCache == null) {
            bracketCache = "[" + getKeyName() + "]";
        }
        return bracketCache;
    }

    public static String getKeyName(int key) {
        if (key == GLFW.GLFW_KEY_UNKNOWN || key <= 0) return "None";
        return switch (key) {
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RShift";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LShift";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCtrl";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCtrl";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "RAlt";
            case GLFW.GLFW_KEY_LEFT_ALT -> "LAlt";
            case GLFW.GLFW_KEY_SPACE -> "Space";
            case GLFW.GLFW_KEY_TAB -> "Tab";
            case GLFW.GLFW_KEY_CAPS_LOCK -> "Caps";
            case GLFW.GLFW_KEY_ESCAPE -> "Esc";
            case GLFW.GLFW_KEY_ENTER -> "Enter";
            case GLFW.GLFW_KEY_BACKSPACE -> "Backspace";
            case GLFW.GLFW_KEY_INSERT -> "Insert";
            case GLFW.GLFW_KEY_DELETE -> "Delete";
            case GLFW.GLFW_KEY_PAGE_UP -> "PgUp";
            case GLFW.GLFW_KEY_PAGE_DOWN -> "PgDn";
            case GLFW.GLFW_KEY_HOME -> "Home";
            case GLFW.GLFW_KEY_END -> "End";
            case GLFW.GLFW_KEY_UP -> "Up";
            case GLFW.GLFW_KEY_DOWN -> "Down";
            case GLFW.GLFW_KEY_LEFT -> "Left";
            case GLFW.GLFW_KEY_RIGHT -> "Right";
            case GLFW.GLFW_KEY_PRINT_SCREEN -> "PrtScn";
            case GLFW.GLFW_KEY_PAUSE -> "Pause";
            case GLFW.GLFW_KEY_SCROLL_LOCK -> "ScrLk";
            case GLFW.GLFW_KEY_NUM_LOCK -> "NumLk";
            case GLFW.GLFW_KEY_KP_DECIMAL -> "Num .";
            case GLFW.GLFW_KEY_KP_DIVIDE -> "Num /";
            case GLFW.GLFW_KEY_KP_MULTIPLY -> "Num *";
            case GLFW.GLFW_KEY_KP_SUBTRACT -> "Num -";
            case GLFW.GLFW_KEY_KP_ADD -> "Num +";
            case GLFW.GLFW_KEY_KP_ENTER -> "Num Enter";
            case GLFW.GLFW_KEY_KP_EQUAL -> "Num =";
            default -> {
                String n = GLFW.glfwGetKeyName(key, 0);
                if (n != null && !n.isEmpty()) {
                    yield n.toUpperCase();
                }
                if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F25) {
                    yield "F" + (key - GLFW.GLFW_KEY_F1 + 1);
                }
                if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) {
                    yield "Num " + (key - GLFW.GLFW_KEY_KP_0);
                }
                try {
                    String disp = InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
                    if (disp != null && !disp.isEmpty() && !disp.startsWith("key.")) {
                        yield disp;
                    }
                } catch (Exception ignored) {
                }
                yield "Key " + key;
            }
        };
    }
}

