package fallbackcgui.client.ui.theme;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ThemeManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("FallbackCGUI");
    public static final ThemeManager INSTANCE = new ThemeManager();

    private final List<Theme> themes = new ArrayList<>();
    private final List<Theme> unmodifiableThemes = Collections.unmodifiableList(themes);
    private volatile int activeIndex = 0;
    private volatile boolean loaded = false;

    private ThemeManager() {
        registerThemes();
    }

    private void registerThemes() {
        themes.add(new Theme(
            "Carbon",
            "Pure neutral dark",
            0xFFF0F1F6,
            0xFF9AA4B2,
            0xA6101012,
            0xFF18181B,
            0x22FFFFFF,
            0xFF808594,
            0x38F0F1F6,
            new int[]{0xFF101012, 0xFF18181B, 0xFFF0F1F6, 0xFF848587}
        ));

        themes.add(new Theme(
            "Slate",
            "Cool gray + electric blue",
            0xFF3B82F6,
            0xFF4496FF,
            0xA6171A21,
            0xFF22262F,
            0x223B82F6,
            0xFF808594,
            0x383B82F6,
            new int[]{0xFF171A21, 0xFF22262F, 0xFF3B82F6, 0xFF204887}
        ));

        themes.add(new Theme(
            "Mocha",
            "Espresso brown + peach",
            0xFFFBB484,
            0xFFFFCF98,
            0xA61A1310,
            0xFF281E19,
            0x22FBB484,
            0xFF808594,
            0x38FBB484,
            new int[]{0xFF1A1310, 0xFF281E19, 0xFFFBB484, 0xFF8A6349}
        ));

        themes.add(new Theme(
            "Cobalt",
            "Uniform deep blue",
            0xFF4680E6,
            0xFF5193FF,
            0xA60E1320,
            0xFF161E2F,
            0x224680E6,
            0xFF808594,
            0x384680E6,
            new int[]{0xFF0E1320, 0xFF161E2F, 0xFF4680E6, 0xFF27467F}
        ));

        themes.add(new Theme(
            "Mauve",
            "Dusty muted purple",
            0xFFCC9DE5,
            0xFFEBB5FF,
            0xA618131B,
            0xFF28202D,
            0x22CC9DE5,
            0xFF808594,
            0x38CC9DE5,
            new int[]{0xFF18131B, 0xFF28202D, 0xFFCC9DE5, 0xFF70567E}
        ));

        themes.add(new Theme(
            "Sage",
            "Soft muted green",
            0xFF87BE8D,
            0xFF9BDAA2,
            0xA6111813,
            0xFF1B231D,
            0x2287BE8D,
            0xFF808594,
            0x3887BE8D,
            new int[]{0xFF111813, 0xFF1B231D, 0xFF87BE8D, 0xFF4A684E}
        ));

        themes.add(new Theme(
            "Sand",
            "Beige paper + gold",
            0xFFD9A65A,
            0xFFFABF68,
            0xA61A1714,
            0xFF28231E,
            0x22D9A65A,
            0xFF808594,
            0x38D9A65A,
            new int[]{0xFF1A1714, 0xFF28231E, 0xFFD9A65A, 0xFF775B32}
        ));

        themes.add(new Theme(
            "Ink",
            "Jet black + cyan ink",
            0xFF06B6D4,
            0xFF07D1F4,
            0xA6030305,
            0xFF0B0B0F,
            0x2206B6D4,
            0xFF808594,
            0x3806B6D4,
            new int[]{0xFF030305, 0xFF0B0B0F, 0xFF06B6D4, 0xFF036475}
        ));

        themes.add(new Theme(
            "Wine",
            "Burgundy + bronze",
            0xFFD98D4D,
            0xFFFAA259,
            0xA6170E10,
            0xFF231518,
            0x22D98D4D,
            0xFF808594,
            0x38D98D4D,
            new int[]{0xFF170E10, 0xFF231518, 0xFFD98D4D, 0xFF774E2A}
        ));

        themes.add(new Theme(
            "Pewter",
            "Brushed steel",
            0xFFB3C6D8,
            0xFFCEE4F8,
            0xA614171A,
            0xFF212529,
            0x22B3C6D8,
            0xFF808594,
            0x38B3C6D8,
            new int[]{0xFF14171A, 0xFF212529, 0xFFB3C6D8, 0xFF626D77}
        ));

        themes.add(new Theme(
            "Olive",
            "Military olive",
            0xFFB4B44D,
            0xFFCFCF59,
            0xA614140E,
            0xFF1E2016,
            0x22B4B44D,
            0xFF808594,
            0x38B4B44D,
            new int[]{0xFF14140E, 0xFF1E2016, 0xFFB4B44D, 0xFF63632A}
        ));

        themes.add(new Theme(
            "Plum",
            "Deep plum",
            0xFF8D4CA6,
            0xFFA257BF,
            0xA619111C,
            0xFF281E2E,
            0x228D4CA6,
            0xFF808594,
            0x388D4CA6,
            new int[]{0xFF19111C, 0xFF281E2E, 0xFF8D4CA6, 0xFF4E2A5B}
        ));

        themes.add(new Theme(
            "Nova",
            "Dark indigo + cyan",
            0xFF22D3EE,
            0xFF68EAF7,
            0xA6040916,
            0xFF0A152A,
            0x2222D3EE,
            0xFF808594,
            0x3822D3EE,
            new int[]{0xFF040916, 0xFF0A152A, 0xFF22D3EE, 0xFF0F3F55}
        ));

        themes.add(new Theme(
            "Rose",
            "Black plum + pink",
            0xFFEC4899,
            0xFFF472B6,
            0xA614050E,
            0xFF210A18,
            0x22EC4899,
            0xFF808594,
            0x38EC4899,
            new int[]{0xFF14050E, 0xFF210A18, 0xFFEC4899, 0xFF4E1834}
        ));

        themes.add(new Theme(
            "Forest",
            "Deep moss + green",
            0xFF10B981,
            0xFF34D399,
            0xA605100A,
            0xFF0A1810,
            0x2210B981,
            0xFF808594,
            0x3810B981,
            new int[]{0xFF05100A, 0xFF0A1810, 0xFF10B981, 0xFF0B3B29}
        ));

        themes.add(new Theme(
            "Aurora",
            "Deep teal + mint",
            0xFF5EEAD4,
            0xFF9CF2E3,
            0xA6041010,
            0xFF081818,
            0x225EEAD4,
            0xFF808594,
            0x385EEAD4,
            new int[]{0xFF041010, 0xFF081818, 0xFF5EEAD4, 0xFF1B4641}
        ));

        themes.add(new Theme(
            "Crimson",
            "Obsidian + red",
            0xFFEF4444,
            0xFFF87171,
            0xA6140709,
            0xFF210C10,
            0x22EF4444,
            0xFF808594,
            0x38EF4444,
            new int[]{0xFF140709, 0xFF210C10, 0xFFEF4444, 0xFF7A2224}
        ));

        themes.add(new Theme(
            "Amber",
            "Charcoal + amber",
            0xFFF59E0B,
            0xFFFBBF24,
            0xA6161108,
            0xFF241B0D,
            0x22F59E0B,
            0xFF808594,
            0x38F59E0B,
            new int[]{0xFF161108, 0xFF241B0D, 0xFFF59E0B, 0xFF7D5108}
        ));

        themes.add(new Theme(
            "Violet",
            "Midnight + violet",
            0xFF8B5CF6,
            0xFFA78BFA,
            0xA60E0A1A,
            0xFF1A132D,
            0x228B5CF6,
            0xFF808594,
            0x388B5CF6,
            new int[]{0xFF0E0A1A, 0xFF1A132D, 0xFF8B5CF6, 0xFF4C3287}
        ));

        themes.add(new Theme(
            "Sunset",
            "Espresso + orange",
            0xFFF97316,
            0xFFFB923C,
            0xA6170C07,
            0xFF26150D,
            0x22F97316,
            0xFF808594,
            0x38F97316,
            new int[]{0xFF170C07, 0xFF26150D, 0xFFF97316, 0xFF833D0B}
        ));

        themes.add(new Theme(
            "Ice",
            "Arctic + sky blue",
            0xFF38BDF8,
            0xFF7DD3FC,
            0xA609131A,
            0xFF10202B,
            0x2238BDF8,
            0xFF808594,
            0x3838BDF8,
            new int[]{0xFF09131A, 0xFF10202B, 0xFF38BDF8, 0xFF1C607E}
        ));
    }

    public synchronized void registerTheme(Theme theme) {
        if (theme != null) {
            themes.add(theme);
        }
    }

    public List<Theme> getThemes() {
        return unmodifiableThemes;
    }

    public synchronized Theme getActiveTheme() {
        if (!loaded) {
            load();
        }
        if (activeIndex < 0 || activeIndex >= themes.size()) {
            activeIndex = 0;
        }
        return themes.get(activeIndex);
    }

    public synchronized int getActiveIndex() {
        if (!loaded) {
            load();
        }
        return activeIndex;
    }

    public synchronized void setActiveTheme(int index) {
        if (index >= 0 && index < themes.size()) {
            this.activeIndex = index;
            this.loaded = true;
            save();
        }
    }

    public synchronized void setActiveTheme(String name) {
        if (name == null) return;
        for (int i = 0; i < themes.size(); i++) {
            if (themes.get(i).name().equalsIgnoreCase(name)) {
                this.activeIndex = i;
                this.loaded = true;
                save();
                return;
            }
        }
    }

    public int getAccent() {
        return getActiveTheme().accent();
    }

    public int getSecondary() {
        return getActiveTheme().secondary();
    }

    public int getBg() {
        return getActiveTheme().bg();
    }

    public int getSurface() {
        return getActiveTheme().surface();
    }

    public int getCardHover() {
        return getActiveTheme().cardHover();
    }

    public int getTextMuted() {
        return getActiveTheme().textMuted();
    }

    public int getBorder() {
        return getActiveTheme().border();
    }

    private Path getConfigFile() {
        Path dir = FabricLoader.getInstance().getConfigDir().resolve("fallbackcgui");
        try {
            Files.createDirectories(dir);
        } catch (Exception e) {
            LOGGER.warn("Failed to create config directory {}", dir, e);
        }
        return dir.resolve("theme.txt");
    }

    private synchronized void save() {
        try {
            Path target = getConfigFile();
            Path tmp = target.resolveSibling("theme.txt.tmp");
            Files.writeString(tmp, getActiveTheme().name(), StandardCharsets.UTF_8);
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            LOGGER.warn("Failed to save active theme", e);
        }
    }

    public synchronized void load() {
        try {
            Path f = getConfigFile();
            if (Files.isRegularFile(f) && Files.size(f) <= 1024L) {
                String name = Files.readString(f, StandardCharsets.UTF_8).trim();
                if (!name.isEmpty()) {
                    for (int i = 0; i < themes.size(); i++) {
                        if (themes.get(i).name().equalsIgnoreCase(name)) {
                            this.activeIndex = i;
                            break;
                        }
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to load active theme", e);
        } finally {
            this.loaded = true;
        }
    }
}

