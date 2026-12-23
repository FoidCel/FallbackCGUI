package fallbackcgui.client.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public final class SoundUtil {
    private static final Identifier UI_SOUND_ID = Identifier.fromNamespaceAndPath("fallbackcgui", "ui");
    private static final SoundEvent UI_SOUND_EVENT = SoundEvent.createVariableRangeEvent(UI_SOUND_ID);

    public static void playToggleSound(boolean enabled) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getSoundManager() == null) return;
        float pitch = enabled ? 1.0f : 0.85f;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(UI_SOUND_EVENT, pitch, 0.6f));
    }

    public static void playClickSound() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getSoundManager() == null) return;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.0f, 0.4f));
    }

    public static void playDeniedSound() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getSoundManager() == null) return;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f, 0.5f));
    }
}

