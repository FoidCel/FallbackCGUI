package fallbackcgui.client;

import com.mojang.blaze3d.platform.InputConstants;
import fallbackcgui.client.module.Module;
import fallbackcgui.client.module.ModuleManager;
import fallbackcgui.client.ui.clickgui.ClickGuiScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class FallbackCguiClient implements ClientModInitializer {
    private static FallbackCguiClient INSTANCE;
    private final ModuleManager moduleManager = new ModuleManager();
    private final boolean[] keyWasDown = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private KeyMapping openGuiKey;

    @Override
    public void onInitializeClient() {
        INSTANCE = this;

        openGuiKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.fallbackcgui.open",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT,
            KeyMapping.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.consumeClick()) {
                if (client.player == null || client.level == null) continue;
                if (client.gui.screen() == null) {
                    client.gui.setScreen(ClickGuiScreen.getInstance());
                }
            }

            if (client.player == null || client.level == null || client.getWindow() == null) return;
            long handle = client.getWindow().handle();
            boolean inGame = (client.gui.screen() == null);
            List<Module> modules = moduleManager.getModules();
            for (int i = 0, n = modules.size(); i < n; i++) {
                Module m = modules.get(i);
                int k = m.getKey();
                if (k <= 0 || k >= keyWasDown.length) continue;
                boolean down = inGame && GLFW.glfwGetKey(handle, k) == GLFW.GLFW_PRESS;
                if (down && !keyWasDown[k]) {
                    m.toggle();
                }
            }
            for (int i = 0, n = modules.size(); i < n; i++) {
                int k = modules.get(i).getKey();
                if (k <= 0 || k >= keyWasDown.length) continue;
                keyWasDown[k] = inGame && GLFW.glfwGetKey(handle, k) == GLFW.GLFW_PRESS;
            }
        });
    }

    public static FallbackCguiClient getInstance() {
        return INSTANCE;
    }

    public ModuleManager getModuleManager() {
        return moduleManager;
    }
}
