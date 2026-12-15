package fallbackcgui.client;

import fallbackcgui.client.module.ModuleManager;
import fallbackcgui.client.ui.clickgui.ClickGuiScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.lwjgl.glfw.GLFW;

public class FallbackCguiClient implements ClientModInitializer {
    public static FallbackCguiClient INSTANCE;
    public final ModuleManager moduleManager = new ModuleManager();
    private boolean wasRightShiftDown = false;

    @Override
    public void onInitializeClient() {
        INSTANCE = this;

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.getWindow() == null) return;
            boolean down = GLFW.glfwGetKey(client.getWindow().handle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
            if (down && !wasRightShiftDown && client.player != null && client.level != null) {
                client.gui.setScreen(ClickGuiScreen.getInstance());
            }
            wasRightShiftDown = down;
        });
    }

    public static FallbackCguiClient getInstance() {
        return INSTANCE;
    }

    public ModuleManager getModuleManager() {
        return moduleManager;
    }
}
