package fallbackcgui.client;

import com.mojang.blaze3d.platform.InputConstants;
import fallbackcgui.client.module.ModuleManager;
import fallbackcgui.client.ui.clickgui.ClickGuiScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class FallbackCguiClient implements ClientModInitializer {
    public static FallbackCguiClient INSTANCE;
    public final ModuleManager moduleManager = new ModuleManager();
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
                if (client.gui.screen() instanceof ClickGuiScreen current) {
                    current.onClose();
                } else if (client.gui.screen() == null) {
                    client.gui.setScreen(ClickGuiScreen.getInstance());
                }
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
