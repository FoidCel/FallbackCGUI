package fallbackcgui.client.ui.clickgui;

import fallbackcgui.client.FallbackCguiClient;
import com.mojang.blaze3d.platform.InputConstants;
import fallbackcgui.client.module.Category;
import fallbackcgui.client.module.Module;
import fallbackcgui.client.module.settings.*;
import fallbackcgui.client.ui.render.Render2D;
import fallbackcgui.client.ui.theme.Theme;
import fallbackcgui.client.ui.theme.ThemeManager;
import fallbackcgui.client.utils.SoundUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class ClickGuiScreen extends Screen {
    public static ClickGuiScreen INSTANCE;

    public static ClickGuiScreen getInstance() {
        if (INSTANCE == null || INSTANCE.font == null || INSTANCE.minecraft == null) {
            INSTANCE = new ClickGuiScreen();
        }
        return INSTANCE;
    }

    public static final Identifier FONT_ID = Identifier.fromNamespaceAndPath("fallbackcgui", "spacemono");
    public static final FontDescription.Resource SPACE_MONO = new FontDescription.Resource(FONT_ID);
    private static final Style FONT_STYLE = Style.EMPTY.withFont(SPACE_MONO);
    private static final Style FONT_STYLE_BOLD = Style.EMPTY.withFont(SPACE_MONO);

    private Category selectedCategory = Category.EXAMPLE_1;
    private Module expandedModule = null;
    private Module drawerModule = null;
    private Module bindingModule = null;
    private KeySetting bindingKeySetting = null;
    private StringSetting editingStringSetting = null;
    private NumberSetting draggingNumberSetting = null;
    private RangeSetting draggingRangeSetting = null;
    private boolean draggingRangeHigh = false;
    private ColorSetting draggingColorSetting = null;
    private int draggingColorBar = 0;

    private String searchFilter = "";
    private boolean searchFocused = false;

    private double leftX = -1;
    private double leftY = -1;
    private double centerX = -1;
    private double centerY = -1;
    private double rightX = -1;
    private double rightY = -1;

    private int draggingPane = 0;
    private double dragOffX = 0;
    private double dragOffY = 0;

    private double centerScroll = 0;
    private double targetCenterScroll = 0;
    private double rightScroll = 0;
    private double targetRightScroll = 0;

    private double islandWidth = 78.0;
    private double targetIslandWidth = 78.0;

    private double drawerProgress = 0.0;
    private double drawerVelocity = 0.0;
    private double contentProgress = 1.0;
    private double contentVelocity = 0.0;

    private long lastNanos = 0;
    private long clickGuiShakeStartTime = 0;
    private Module resetConfirmModule = null;
    private long resetConfirmTime = 0;
    private long resetShakeStartTime = 0;
    private static final long START_NANOS = System.nanoTime();

    private double frameDt = 0.016;

    private static final class Spring {
        double pos, vel; boolean init;
        void snap(double v) { pos = v; vel = 0; init = true; }
        void update(double target, double w, double dt) {
            double d = pos - target;
            double tmp = (vel + w * d) * dt;
            double e = Math.exp(-w * dt);
            pos = target + (d + tmp) * e;
            vel = (vel - w * tmp) * e;
            if (Math.abs(pos - target) < 0.001 && Math.abs(vel) < 0.01) { pos = target; vel = 0; }
        }
    }

    private final Spring catSpring = new Spring();
    private final Spring modSpring = new Spring();
    private double catVis = 0.0, modVis = 0.0;
    private float[] catHover = new float[Category.values().length];
    private float[] modHover = new float[64];
    private float[] modEnable = new float[64];

    private boolean showingThemes = false;
    private float themeTabHover = 0.0f;
    private double themeScroll = 0.0;
    private double targetThemeScroll = 0.0;

    public static final int[] MC_COLORS = {
        0x000000, 0x0000AA, 0x00AA00, 0x00AAAA,
        0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
        0x555555, 0x5555FF, 0x55FF55, 0x55FFFF,
        0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
    };

    private static int GREY_START = 0xFFFFFFFF;
    private static int GREY_END   = 0xFF9AA4B2;

    private static int BG_COLOR = 0xA6111318;
    private static int CARD_HOVER = 0x22FFFFFF;

    private static int GRAD_START = GREY_START;
    private static int GRAD_END = GREY_END;

    private static int MOD_HEADER_COLOR = GREY_START;
    private static int MOD_GRAD_TOP = GREY_START;
    private static int MOD_GRAD_BOT = GREY_END;

    private static int ACCENT_PILL = (0x3D << 24) | (GREY_START & 0x00FFFFFF);
    private static int TEXT_MUTED = 0xCCD5E0EB;
    private static int TEXT_SUB = 0x88A5B4C4;

    private static int PILL_FILL_A = (0x42 << 24) | (GREY_START & 0x00FFFFFF);
    private static int PILL_FILL_B = (0x29 << 24) | (GREY_END & 0x00FFFFFF);
    private static int PILL_BORDER_A = (0x8C << 24) | (GREY_START & 0x00FFFFFF);
    private static int PILL_BORDER_B = (0x4D << 24) | (GREY_END & 0x00FFFFFF);
    private static int BAR_TOP = GREY_START;
    private static int BAR_BOT = GREY_END;
    private static int PILL_HIGHLIGHT = 0x1AFFFFFF;
    private static int HOVER_WASH = 0x10FFFFFF;
    private static int TEXT_DIM = 0xFF7D8594;
    private static int TEXT_HOVER = 0xFFC3C9D4;
    private static int CHEVRON_COLOR = GREY_START;
    private static final float PILL_BORDER_PHYS = 1.5f;

    private static final float FADE_SLIDE = 10.0f;

    private void updateThemeColors() {
        Theme theme = ThemeManager.INSTANCE.getActiveTheme();
        GREY_START = theme.accent();
        GREY_END = theme.secondary();
        BG_COLOR = theme.bg();
        CARD_HOVER = theme.cardHover();
        GRAD_START = GREY_START;
        GRAD_END = GREY_END;
        MOD_HEADER_COLOR = GREY_START;
        MOD_GRAD_TOP = GREY_START;
        MOD_GRAD_BOT = GREY_END;
        ACCENT_PILL = (0x3D << 24) | (GREY_START & 0x00FFFFFF);
        TEXT_MUTED = theme.textMuted();
        PILL_FILL_A = (0x42 << 24) | (GREY_START & 0x00FFFFFF);
        PILL_FILL_B = (0x29 << 24) | (GREY_END & 0x00FFFFFF);
        PILL_BORDER_A = (0x8C << 24) | (GREY_START & 0x00FFFFFF);
        PILL_BORDER_B = (0x4D << 24) | (GREY_END & 0x00FFFFFF);
        BAR_TOP = GREY_START;
        BAR_BOT = GREY_END;
        CHEVRON_COLOR = GREY_START;
    }

    public ClickGuiScreen() {
        super(Component.literal("ClickGuiScreen"));
    }

    public boolean isBindingOrEditing() {
        return bindingModule != null || bindingKeySetting != null || editingStringSetting != null || searchFocused;
    }

    private boolean hasConfigurableSettings(Module m) {
        if (m == null) return false;
        if (m.getSettings().isEmpty()) return false;
        for (Setting<?> s : m.getSettings()) {
            if (!(s instanceof KeySetting)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onClose() {
        bindingModule = null;
        editingStringSetting = null;
        searchFocused = false;
        draggingPane = 0;
        
        super.onClose();
    }

    @Override
    public void removed() {
        Render2D.clearBakedCache();
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean isInGameUi() {
        return true;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float delta) {
    }

    private Component styled(String text) {
        return Component.literal(text).setStyle(FONT_STYLE);
    }

    private Component styledBold(String text) {
        return Component.literal(text).setStyle(FONT_STYLE_BOLD);
    }

    private void drawGradientText(GuiGraphicsExtractor extractor, String text, int startX, int y, int color1, int color2, float time, float speed, float charDelay, boolean bold) {
        MutableComponent root = Component.empty();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            String chStr = String.valueOf(c);
            float phase = time * speed - i * charDelay;
            float frac = (float) (Math.sin(phase) + 1.0) * 0.5f;
            int chCol = Render2D.interpolateColor(color1, color2, frac);

            Style style = (bold ? FONT_STYLE_BOLD : FONT_STYLE).withColor(chCol);
            root.append(Component.literal(chStr).setStyle(style));
        }
        extractor.text(this.font, root, startX, y, 0xFFFFFFFF, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        if (lastNanos == 0) lastNanos = now;
        double dt = Math.max(0.0, Math.min(0.05, (now - lastNanos) / 1_000_000_000.0));
        lastNanos = now;
        frameDt = dt;

        int totalH = 300;
        int leftW = 140;
        int centerW = 270;
        int rightW = 230;

        int maxLayoutW = leftW + 14 + centerW + 14 + rightW;
        int startX = (this.width - maxLayoutW) / 2;
        int baseY = (this.height - totalH) / 2 + 18;
        leftX = startX;
        leftY = baseY;
        centerX = leftX + leftW + 14;
        centerY = baseY;
        rightX = centerX + centerW + 14;
        rightY = baseY;

        double targetDrawer = (expandedModule != null) ? 1.0 : 0.0;
        double wSpring = (expandedModule != null) ? 18.0 : 24.0;

        double deltaDrawer = drawerProgress - targetDrawer;
        double tempDrawer = (drawerVelocity + wSpring * deltaDrawer) * dt;
        double eDrawer = Math.exp(-wSpring * dt);
        drawerProgress = targetDrawer + (deltaDrawer + tempDrawer) * eDrawer;
        drawerVelocity = (drawerVelocity - wSpring * tempDrawer) * eDrawer;

        if (Math.abs(drawerProgress - targetDrawer) < 0.0005 && Math.abs(drawerVelocity) < 0.005) {
            drawerProgress = targetDrawer;
            drawerVelocity = 0.0;
        }

        double deltaContent = contentProgress - 1.0;
        double tempContent = (contentVelocity + wSpring * deltaContent) * dt;
        double eContent = Math.exp(-wSpring * dt);
        contentProgress = 1.0 + (deltaContent + tempContent) * eContent;
        contentVelocity = (contentVelocity - wSpring * tempContent) * eContent;

        if (Math.abs(contentProgress - 1.0) < 0.0005 && Math.abs(contentVelocity) < 0.005) {
            contentProgress = 1.0;
            contentVelocity = 0.0;
        }

        if (expandedModule != null) {
            if (drawerModule != expandedModule) {
                drawerModule = expandedModule;
                contentProgress = 0.0;
                contentVelocity = 0.0;
            }
        } else if (drawerProgress <= 0.0005) {
            drawerModule = null;
        }

        float pClamped = Math.max(0.0f, Math.min(1.0f, (float) drawerProgress));
        float paneX = (float) (rightX - FADE_SLIDE * (1.0f - pClamped));
        float paneY = (float) rightY;

        updateThemeColors();

        renderDynamicIsland(extractor, mouseX, mouseY);

        if (showingThemes) {
            renderThemesPage(extractor, (int) centerX, (int) centerY, centerW + rightW + 14, totalH, mouseX, mouseY);
            renderLeftCategoryPane(extractor, (int) leftX, (int) leftY, leftW, totalH, mouseX, mouseY);
        } else {
            if (drawerProgress > 0.0005 || expandedModule != null) {
                renderRightSettingsPane(extractor, paneX, paneY, rightW, totalH, (int) centerX + centerW, mouseX, mouseY);
            }

            renderCenterModulePane(extractor, (int) centerX, (int) centerY, centerW, totalH, mouseX, mouseY);
            renderLeftCategoryPane(extractor, (int) leftX, (int) leftY, leftW, totalH, mouseX, mouseY);
        }

        super.extractRenderState(extractor, mouseX, mouseY, delta);
    }

    private void renderDynamicIsland(GuiGraphicsExtractor extractor, int mouseX, int mouseY) {
        float t = (float) ((System.nanoTime() - START_NANOS) / 1_000_000_000.0);
        float speed = 3.0f;
        float charDelay = 0.35f;

        int searchW = this.font != null ? this.font.width(styledBold("Search")) : 42;
        if (searchFocused || !searchFilter.isEmpty()) {
            if (!searchFilter.isEmpty()) {
                String fullText = searchFilter + (searchFocused ? "_" : "");
                int textW = this.font != null ? this.font.width(styledBold(fullText)) : 40;
                targetIslandWidth = Math.max(76.0, textW + 46.0);
            } else {
                targetIslandWidth = 58.0;
            }
        } else {
            targetIslandWidth = searchW + 36.0;
        }

        islandWidth = Render2D.animate(targetIslandWidth, islandWidth, 0.45);

        int iw = (int) Math.round(islandWidth);
        int ix = (this.width - iw) / 2;
        int iy = 14;
        int ih = 30;

        Render2D.drawRoundedRect(extractor, ix, iy, iw, ih, 15.0f, BG_COLOR);

        float dotFrac = (float) (Math.sin(t * speed) + 1.0) * 0.5f;
        int dotColor = Render2D.interpolateColor(GRAD_START, GRAD_END, dotFrac);
        Render2D.drawCircleSdf(extractor, ix + 14.0f, iy + 15.0f, 4.0f, dotColor);

        if (searchFocused || !searchFilter.isEmpty()) {
            if (!searchFilter.isEmpty()) {
                drawGradientText(extractor, searchFilter + (searchFocused ? "_" : ""), ix + 25, iy + 11, GRAD_START, GRAD_END, t, speed, charDelay, true);
                boolean hovX = mouseX >= ix + iw - 20 && mouseX <= ix + iw - 4 && mouseY >= iy + 6 && mouseY <= iy + 24;
                extractor.text(this.font, styled("x"), ix + iw - 15, iy + 10, hovX ? 0xFFFFFFFF : TEXT_MUTED, false);
            } else {
                float waveSpeed = (float) (2.0 * Math.PI * 1.2);
                float delay = 0.6f;
                float amplitude = 3.0f;
                float baseRadius = 2.0f;

                float startCenterX = ix + 27.0f;
                float dotSpacing = 7.0f;
                float baseCenterY = iy + 15.0f;

                for (int i = 0; i < 3; i++) {
                    float phase = t * waveSpeed - i * delay;
                    float w = (float) Math.sin(phase);
                    float offsetY = -amplitude * w;
                    float s = 0.5f + 0.5f * w;
                    float smoothS = s * s * (3.0f - 2.0f * s);

                    float radius = baseRadius * (0.85f + 0.25f * smoothS);
                    int alpha = Math.max(0, Math.min(255, Math.round(255.0f * (0.6f + 0.4f * smoothS))));
                    int rgb = Render2D.interpolateColor(GRAD_START, GRAD_END, smoothS) & 0x00FFFFFF;
                    int dotCol = (alpha << 24) | rgb;

                    float cx = startCenterX + i * dotSpacing;
                    float cy = baseCenterY + offsetY;

                    Render2D.drawCircleSdf(extractor, cx, cy, radius, dotCol);
                }
            }
        } else {
            drawGradientText(extractor, "Search", ix + 25, iy + 11, GRAD_START, GRAD_END, t, speed, charDelay, true);
        }
    }

    private void renderLeftCategoryPane(GuiGraphicsExtractor extractor, int x, int y, int w, int h, int mouseX, int mouseY) {
        Render2D.drawRoundedRect(extractor, x, y, w, h, 16.0f, BG_COLOR);

        int startY = y + 16;
        Category[] cats = Category.values();
        float time = (float) ((System.nanoTime() - START_NANOS) / 1_000_000_000.0);

        double catTarget = showingThemes ? -100.0 : (selectedCategory.ordinal() * 36.0);
        if (!catSpring.init) catSpring.snap(catTarget);
        catSpring.update(catTarget, 22.0, frameDt);
        double catVisTarget = (!showingThemes && searchFilter.isEmpty()) ? 1.0 : 0.0;
        catVis += (catVisTarget - catVis) * (1.0 - Math.exp(-18.0 * frameDt));
        if (!showingThemes && catVis > 0.01) {
            Render2D.drawSelectionPill(extractor, x + 10, startY + (float) catSpring.pos, w - 20, 30, 8.0f, (float) catVis);
        }

        if (catHover.length < cats.length) {
            catHover = new float[cats.length];
        }
        int catY = startY;
        for (int idx = 0; idx < cats.length; idx++) {
            Category cat = cats[idx];
            boolean isHovered = mouseX >= x + 10 && mouseX <= x + w - 10 && mouseY >= catY && mouseY <= catY + 30;

            float sel = (!showingThemes ? Render2D.smoothstep((float) Math.max(0, 1.0 - Math.abs(catSpring.pos - idx * 36.0) / 36.0)) * (float) catVis : 0.0f);

            catHover[idx] += ((isHovered ? 1.0f : 0.0f) - catHover[idx]) * (float) (1.0 - Math.exp(-20.0 * frameDt));

            float washAlpha = catHover[idx] * (1.0f - sel);
            if (washAlpha > 0.02f) {
                Render2D.drawRoundedRect(extractor, x + 10, catY, w - 20, 30, 8.0f, applyAlpha(HOVER_WASH, washAlpha));
            }

            int textShiftX = (int) Math.round(3.0f * sel);

            if (!showingThemes && cat == selectedCategory && searchFilter.isEmpty()) {
                drawGradientText(extractor, cat.getDisplayName(), x + 18 + textShiftX, catY + 10, GRAD_START, GRAD_END, time + idx * 0.4f, 2.2f, 0.22f, true);
            } else {
                int textColor = Render2D.interpolateColor(
                    Render2D.interpolateColor(TEXT_DIM, TEXT_HOVER, catHover[idx]),
                    0xFFFFFFFF,
                    sel
                );
                extractor.text(this.font, styledBold(cat.getDisplayName()), x + 18 + textShiftX, catY + 10, textColor, false);
            }

            catY += 36;
        }

        int themeY = y + h - 42;
        boolean isThemeHovered = mouseX >= x + 10 && mouseX <= x + w - 10 && mouseY >= themeY && mouseY <= themeY + 30;
        themeTabHover += ((isThemeHovered ? 1.0f : 0.0f) - themeTabHover) * (float) (1.0 - Math.exp(-20.0 * frameDt));

        if (showingThemes) {
            Render2D.drawSelectionPill(extractor, x + 10, themeY, w - 20, 30, 8.0f, 1.0f);
        } else if (themeTabHover > 0.02f) {
            Render2D.drawRoundedRect(extractor, x + 10, themeY, w - 20, 30, 8.0f, applyAlpha(HOVER_WASH, themeTabHover));
        }

        float palX = x + 24.0f;
        float palY = themeY + 15.0f;
        int palCol = showingThemes ? 0xFFFFFFFF : Render2D.interpolateColor(TEXT_DIM, TEXT_HOVER, themeTabHover);
        Render2D.drawCircleSdf(extractor, palX, palY, 5.0f, palCol);
        Render2D.drawCircleSdf(extractor, palX - 1.5f, palY - 1.5f, 1.0f, 0xFFEF4444);
        Render2D.drawCircleSdf(extractor, palX + 1.5f, palY - 1.5f, 1.0f, 0xFF3B82F6);
        Render2D.drawCircleSdf(extractor, palX, palY + 1.5f, 1.0f, 0xFFFBBF24);

        int shiftTheme = showingThemes ? 3 : 0;
        if (showingThemes) {
            drawGradientText(extractor, "Theme", (int)(palX + 12 + shiftTheme), themeY + 10, GRAD_START, GRAD_END, time + 1.5f, 2.2f, 0.22f, true);
        } else {
            extractor.text(this.font, styledBold("Theme"), (int)(palX + 12 + shiftTheme), themeY + 10, palCol, false);
        }
    }

    private void renderThemesPage(GuiGraphicsExtractor extractor, int x, int y, int w, int h, int mouseX, int mouseY) {
        Render2D.drawRoundedRect(extractor, x, y, w, h, 16.0f, BG_COLOR);

        int padX = 24;
        int titleY = y + 20;

        extractor.text(this.font, styledBold("Themes"), x + padX, titleY, 0xFFFFFFFF, false);
        extractor.text(this.font, styled("colors"), x + padX, titleY + 14, 0xFF88A5B4, false);

        int listTop = titleY + 36;
        int listBottom = y + h - 16;
        extractor.enableScissor(x + 1, listTop, x + w - 1, listBottom);

        themeScroll = Render2D.animate(targetThemeScroll, themeScroll, 0.45);

        List<Theme> themes = ThemeManager.INSTANCE.getThemes();
        int cols = 3;
        int gapX = 14;
        int gapY = 14;
        int usableW = w - padX * 2;
        int cardW = (usableW - (cols - 1) * gapX) / cols;
        int cardH = 72;

        int activeIdx = ThemeManager.INSTANCE.getActiveIndex();

        for (int i = 0; i < themes.size(); i++) {
            Theme t = themes.get(i);
            int col = i % cols;
            int row = i / cols;

            int cx = x + padX + col * (cardW + gapX);
            int cy = listTop + 6 + row * (cardH + gapY) + (int) Math.round(themeScroll);

            if (cy + cardH < listTop - 10 || cy > listBottom + 10) continue;

            boolean sel = (i == activeIdx);
            boolean hov = mouseX >= cx && mouseX <= cx + cardW && mouseY >= cy && mouseY <= cy + cardH && mouseY >= listTop && mouseY <= listBottom;

            int cardBg = sel ? 0xD922262F : (hov ? 0xBF1E222B : 0xA6181B22);
            int cardBorder = sel ? t.accent() : (hov ? 0x4DFFFFFF : 0x22FFFFFF);
            float borderThick = sel ? 1.5f : 1.0f;

            Render2D.drawRoundedRectWithBorder(extractor, cx, cy, cardW, cardH, 9.0f, cardBg, cardBorder, borderThick);

            int swX = cx + 8;
            int swY = cy + 8;
            int swW = cardW - 16;
            int swH = 24;

            int[] swatches = t.swatches();
            int numSw = swatches.length;
            float swSliceW = (float) swW / numSw;
            for (int s = 0; s < numSw; s++) {
                float sx = swX + s * swSliceW;
                float sW = (s == numSw - 1) ? (swX + swW - sx) : swSliceW;
                Render2D.drawRect(extractor, (int) sx, swY, (int) Math.ceil(sW), swH, swatches[s]);
            }

            int textY = swY + swH + 9;
            extractor.text(this.font, styledBold(t.name()), swX, textY, 0xFFFFFFFF, false);
        }

        extractor.disableScissor();

        int totalRows = (themes.size() + cols - 1) / cols;
        int totalContentH = totalRows * (cardH + gapY) + 20;
        int viewH = listBottom - listTop;
        double minScroll = viewH < totalContentH ? (viewH - totalContentH) : 0;
        if (targetThemeScroll < minScroll) targetThemeScroll = minScroll;
        if (targetThemeScroll > 0) targetThemeScroll = 0;
    }

    private void renderCenterModulePane(GuiGraphicsExtractor extractor, int x, int y, int w, int h, int mouseX, int mouseY) {
        Render2D.drawRoundedRect(extractor, x, y, w, h, 16.0f, BG_COLOR);

        String headerTitle = searchFilter.isEmpty() ? selectedCategory.getDisplayName() : "Search Results";
        int titleW = this.font.width(styledBold(headerTitle));
        int titleX = x + (w - titleW) / 2;
        drawGradientText(extractor, headerTitle, titleX, y + 16, GRAD_START, GRAD_END, (float) ((System.nanoTime() - START_NANOS) / 1_000_000_000.0), 3.0f, 0.35f, true);

        int listTop = y + 36;
        int listBottom = y + h - 10;
        extractor.enableScissor(x + 1, listTop, x + w - 1, listBottom);

        centerScroll = Render2D.animate(targetCenterScroll, centerScroll, 0.50);
        int curY = listTop + 4 + (int) Math.round(centerScroll);

        List<Module> mods = getFilteredModules();
        if (mods.isEmpty()) {
            extractor.text(this.font, styled("No modules found"), x + 20, curY + 10, TEXT_SUB, false);
        }

        if (mods.size() > modHover.length) {
            modHover = java.util.Arrays.copyOf(modHover, Math.max(mods.size(), modHover.length * 2));
            modEnable = java.util.Arrays.copyOf(modEnable, Math.max(mods.size(), modEnable.length * 2));
        }

        long now = System.currentTimeMillis();
        boolean isShaking = (now - clickGuiShakeStartTime) < 300;
        float time = (float) ((System.nanoTime() - START_NANOS) / 1_000_000_000.0);

        for (int idx = 0; idx < mods.size(); idx++) {
            Module m = mods.get(idx);
            boolean isHovered = mouseX >= x + 10 && mouseX <= x + w - 10 && mouseY >= curY && mouseY <= curY + 28;

            int shakeOffset = 0;
            if (isShaking && m.getName().equalsIgnoreCase("ClickGUI")) {
                double elapsed = (now - clickGuiShakeStartTime) / 1000.0;
                shakeOffset = (int) Math.round(Math.sin(elapsed * 45.0) * 4.0);
            }

            modHover[idx] += ((isHovered ? 1.0f : 0.0f) - modHover[idx]) * (float) (1.0 - Math.exp(-20.0 * frameDt));
            float targetEn = m.isEnabled() ? 1.0f : 0.0f;
            modEnable[idx] += (targetEn - modEnable[idx]) * (float) (1.0 - Math.exp(-20.0 * frameDt));
            float enAlpha = modEnable[idx];

            if (curY + 28 >= listTop && curY <= listBottom) {
                if (enAlpha > 0.01f) {
                    Render2D.drawSelectionPill(extractor, x + 10 + shakeOffset, curY, w - 20, 28, 6.0f, enAlpha, false);
                }

                float washAlpha = modHover[idx] * (1.0f - enAlpha);
                if (washAlpha > 0.02f) {
                    Render2D.drawRoundedRect(extractor, x + 10 + shakeOffset, curY, w - 20, 28, 6.0f, applyAlpha(HOVER_WASH, washAlpha));
                }

                int textShiftX = (int) Math.round(3.0f * enAlpha);
                int startTextX = x + 18 + shakeOffset + textShiftX;
                if (m.getName().equalsIgnoreCase("ClickGUI")) {
                    int nameCol = isShaking ? 0xFFFF1744 : TEXT_SUB;
                    extractor.text(this.font, styledBold(m.getName()), startTextX, curY + 10, nameCol, false);
                } else {
                    if (m.isEnabled()) {
                        drawGradientText(extractor, m.getName(), startTextX, curY + 10, MOD_GRAD_TOP, MOD_GRAD_BOT, time + idx * 0.4f, 2.2f, 0.22f, true);
                    } else {
                        int nameColor = Render2D.interpolateColor(
                            Render2D.interpolateColor(TEXT_DIM, TEXT_HOVER, modHover[idx]),
                            0xFFFFFFFF,
                            enAlpha
                        );
                        extractor.text(this.font, styled(m.getName()), startTextX, curY + 10, nameColor, false);
                    }
                }

                if (expandedModule == m && drawerProgress > 0.02) {
                    float chevAlpha = (float) Math.min(1.0, drawerProgress);
                    Render2D.drawChevron(extractor, x + w - 20 + shakeOffset + 3.0f, curY + 14, 2.0f, 0.9f, applyAlpha(CHEVRON_COLOR, chevAlpha));
                }
            }

            curY += 32;
        }

        extractor.disableScissor();
    }

    private void renderRightSettingsPane(GuiGraphicsExtractor extractor, float x, float y, int fullW, int h, int clipLeft, int mouseX, int mouseY) {
        if (drawerModule == null) return;

        extractor.enableScissor(clipLeft, (int) y - 10, this.width, (int) y + h + 20);

        try {
            float p = Math.max(0.0f, Math.min(1.0f, (float) drawerProgress));
            float pEff = Math.min(p, (float) contentProgress);

            float pFadeClamped = Math.max(0.0f, Math.min(1.0f, p / 0.7f));
            float fade = pFadeClamped * pFadeClamped * (3.0f - 2.0f * pFadeClamped);
            int paneFillColor = applyAlpha(BG_COLOR, fade);
            Render2D.drawRoundedRect(extractor, x, y, (float) fullW, (float) h, 16.0f, paneFillColor);

            int listTop = (int) Math.floor(y + 12.0f);
            int listBottom = (int) Math.ceil(y + h - 10.0f);
            extractor.enableScissor(clipLeft, listTop, this.width, listBottom);

            try {
                rightScroll = Render2D.animate(targetRightScroll, rightScroll, 0.50);

                int intX = (int) Math.round(x);
                int setY = (int) y + 16 + (int) Math.round(rightScroll);
                int k = 1;

                float delayK = Math.min(0.04f * k, 0.15f);
                float localK = Math.max(0.0f, Math.min(1.0f, (pEff - 0.15f - delayK) / 0.50f));
                float easeK = Render2D.easeOutCubic(localK);
                float aK = easeK * fade;
                float offXK = (1.0f - easeK) * 6.0f;

                if (aK >= 0.02f) {
                    String kName = drawerModule.getKey() == GLFW.GLFW_KEY_UNKNOWN ? "None" : getKeyName(drawerModule.getKey());
                    String kVal = (bindingModule == drawerModule) ? "..." : kName;

                    int keyLabelCol = applyAlpha(TEXT_MUTED, aK);
                    extractor.text(this.font, styled("Keybind"), (int) (intX + 18 + offXK), setY + 4, keyLabelCol, false);
                    int kw = this.font.width(styled(kVal));
                    int kColor = (bindingModule == drawerModule) ? GRAD_START : MOD_GRAD_TOP;
                    extractor.text(this.font, styledBold(kVal), (int) (intX + fullW - 20 - kw + offXK), setY + 4, applyAlpha(kColor, aK), false);
                }
                setY += 26;
                k++;

                for (Setting<?> sSetting : drawerModule.getSettings()) {
                    if (!sSetting.isVisible()) continue;

                    delayK = Math.min(0.04f * k, 0.15f);
                    localK = Math.max(0.0f, Math.min(1.0f, (pEff - 0.15f - delayK) / 0.50f));
                    easeK = Render2D.easeOutCubic(localK);
                    aK = easeK * fade;
                    offXK = (1.0f - easeK) * 6.0f;

                    if (aK < 0.02f) {
                        if (sSetting instanceof BooleanSetting) setY += 26;
                        else if (sSetting instanceof NumberSetting || sSetting instanceof RangeSetting) setY += 30;
                        else if (sSetting instanceof ColorSetting cs && cs.isExpanded()) setY += (false) ? 54 : 104;
                        else setY += 26;
                        k++;
                        continue;
                    }

                    if (sSetting instanceof BooleanSetting bool) {
                        boolean hov = p >= 0.6f && mouseX >= rightX + 12 && mouseX <= rightX + fullW - 12 && mouseY >= setY && mouseY <= setY + 22;
                        if (hov) {
                            Render2D.drawRoundedRect(extractor, intX + 12 + offXK, setY, fullW - 24, 22, 6.0f, applyAlpha(CARD_HOVER, aK));
                        }

                        int labelCol = bool.getValue() ? MOD_GRAD_TOP : TEXT_MUTED;
                        extractor.text(this.font, styled(sSetting.getName()), (int) (intX + 18 + offXK), setY + 7, applyAlpha(labelCol, aK), false);

                        String boolState = bool.getValue() ? "ON" : "OFF";
                        int bsw = this.font.width(styled(boolState));
                        int bsCol = bool.getValue() ? MOD_GRAD_TOP : TEXT_SUB;
                        extractor.text(this.font, styledBold(boolState), (int) (intX + fullW - 20 - bsw + offXK), setY + 7, applyAlpha(bsCol, aK), false);

                        setY += 26;

                    } else if (sSetting instanceof NumberSetting num) {
                        extractor.text(this.font, styled(num.getName()), (int) (intX + 18 + offXK), setY + 2, applyAlpha(TEXT_MUTED, aK), false);
                        String valStr = String.valueOf(Math.round(num.getValue() * 100.0) / 100.0);
                        int valW = this.font.width(styled(valStr));
                        extractor.text(this.font, styledBold(valStr), (int) (intX + fullW - 20 - valW + offXK), setY + 2, applyAlpha(MOD_GRAD_TOP, aK), false);

                        int barX = (int) (intX + 18 + offXK);
                        int barY = setY + 16;
                        int barW = fullW - 36;
                        Render2D.drawPill(extractor, barX, barY, barW, 4, applyAlpha(0x33FFFFFF, aK));

                        double pct = Math.max(0.0, Math.min(1.0, (num.getValue() - num.getMin()) / (num.getMax() - num.getMin())));
                        int fillW = (int) Math.round(barW * pct);
                        if (fillW > 0) {
                            Render2D.drawPill(extractor, barX, barY, fillW, 4, applyAlpha(MOD_GRAD_TOP, aK));
                        }
                        Render2D.drawRoundedRect(extractor, barX + fillW - 4, barY - 3, 8, 10, 4.0f, applyAlpha(0xFFFFFFFF, aK));

                        if (p >= 0.6f && draggingNumberSetting == num) {
                            double dragPct = Math.max(0.0, Math.min(1.0, (mouseX - barX) / (double) barW));
                            double val = num.getMin() + dragPct * (num.getMax() - num.getMin());
                            num.setValue(Math.round(val * 100.0) / 100.0);
                            onSettingChanged();
                        }

                        setY += 30;

                    } else if (sSetting instanceof RangeSetting rng) {
                        extractor.text(this.font, styled(rng.getName()), (int) (intX + 18 + offXK), setY + 2, applyAlpha(TEXT_MUTED, aK), false);
                        String valStr = (Math.round(rng.getLow() * 100.0) / 100.0) + " - " + (Math.round(rng.getHigh() * 100.0) / 100.0);
                        int valW = this.font.width(styled(valStr));
                        extractor.text(this.font, styledBold(valStr), (int) (intX + fullW - 20 - valW + offXK), setY + 2, applyAlpha(MOD_GRAD_TOP, aK), false);

                        int barX = (int) (intX + 18 + offXK);
                        int barY = setY + 16;
                        int barW = fullW - 36;
                        Render2D.drawPill(extractor, barX, barY, barW, 4, applyAlpha(0x33FFFFFF, aK));

                        double pctLow = Math.max(0.0, Math.min(1.0, (rng.getLow() - rng.getMin()) / (rng.getMax() - rng.getMin())));
                        double pctHigh = Math.max(0.0, Math.min(1.0, (rng.getHigh() - rng.getMin()) / (rng.getMax() - rng.getMin())));
                        int minX = (int) Math.round(barW * pctLow);
                        int maxX = (int) Math.round(barW * pctHigh);

                        if (maxX > minX) {
                            Render2D.drawPill(extractor, barX + minX, barY, maxX - minX, 4, applyAlpha(MOD_GRAD_TOP, aK));
                        }
                        Render2D.drawRoundedRect(extractor, barX + minX - 4, barY - 3, 8, 10, 4.0f, applyAlpha(0xFFFFFFFF, aK));
                        Render2D.drawRoundedRect(extractor, barX + maxX - 4, barY - 3, 8, 10, 4.0f, applyAlpha(0xFFFFFFFF, aK));

                        if (p >= 0.6f && draggingRangeSetting == rng) {
                            double dragPct = Math.max(0.0, Math.min(1.0, (mouseX - barX) / (double) barW));
                            double val = rng.getMin() + dragPct * (rng.getMax() - rng.getMin());
                            val = Math.round(val * 100.0) / 100.0;
                            if (draggingRangeHigh) {
                                if (val < rng.getLow()) {
                                    rng.setLow(val);
                                }
                                rng.setHigh(val);
                            } else {
                                if (val > rng.getHigh()) {
                                    rng.setHigh(val);
                                }
                                rng.setLow(val);
                            }
                            onSettingChanged();
                        }

                        setY += 30;

                    } else if (sSetting instanceof ModeSetting mode) {
                        boolean hov = p >= 0.6f && mouseX >= rightX + 12 && mouseX <= rightX + fullW - 12 && mouseY >= setY && mouseY <= setY + 22;
                        if (hov) {
                            Render2D.drawRoundedRect(extractor, intX + 12 + offXK, setY, fullW - 24, 22, 6.0f, applyAlpha(CARD_HOVER, aK));
                        }

                        extractor.text(this.font, styled(mode.getName()), (int) (intX + 18 + offXK), setY + 7, applyAlpha(TEXT_MUTED, aK), false);
                        String mVal = mode.getValue();
                        int mW = this.font.width(styled(mVal));
                        extractor.text(this.font, styledBold(mVal), (int) (intX + fullW - 20 - mW + offXK), setY + 7, applyAlpha(MOD_GRAD_TOP, aK), false);
                        setY += 26;

                    } else if (sSetting instanceof StringSetting str) {
                        boolean isEditing = (editingStringSetting == str);
                        boolean hov = p >= 0.6f && mouseX >= rightX + 12 && mouseX <= rightX + fullW - 12 && mouseY >= setY && mouseY <= setY + 22;
                        if (hov || isEditing) {
                            Render2D.drawRoundedRect(extractor, intX + 12 + offXK, setY, fullW - 24, 22, 6.0f, applyAlpha(isEditing ? ACCENT_PILL : CARD_HOVER, aK));
                        }

                        String val = str.getValue();
                        String label = val.isEmpty() ? (isEditing ? "_" : "N/A") : val + (isEditing ? "_" : "");
                        extractor.text(this.font, styled(str.getName()), (int) (intX + 18 + offXK), setY + 7, applyAlpha(TEXT_MUTED, aK), false);
                        int lw = this.font.width(styledBold(label));
                        extractor.text(this.font, styledBold(label), (int) (intX + fullW - 20 - lw + offXK), setY + 7, applyAlpha(isEditing ? 0xFFFFFFFF : MOD_GRAD_TOP, aK), false);
                        setY += 26;

                    } else if (sSetting instanceof ColorSetting col) {
                        boolean isExp = col.isExpanded();
                        boolean hov = p >= 0.6f && mouseX >= rightX + 12 && mouseX <= rightX + fullW - 12 && mouseY >= setY && mouseY <= setY + 22;
                        if (hov || isExp) {
                            Render2D.drawRoundedRect(extractor, intX + 12 + offXK, setY, fullW - 24, 22, 6.0f, applyAlpha(isExp ? ACCENT_PILL : CARD_HOVER, aK));
                        }

                        extractor.text(this.font, styled(col.getName()), (int) (intX + 18 + offXK), setY + 7, applyAlpha(TEXT_MUTED, aK), false);
                        int previewColor = 0xFF000000 | (col.getRGB() & 0x00FFFFFF);
                        Render2D.drawRoundedRect(extractor, intX + fullW - 36 + offXK, setY + 4, 16, 14, 4.0f, applyAlpha(previewColor, aK));
                        setY += 26;

                        if (isExp) {
                            int pickerX = (int) (intX + 14 + offXK);
                            int pickerW = fullW - 28;
                            int pickerY = setY;
                            int pickerH = 104;

                            Render2D.drawRoundedRectWithBorder(extractor, pickerX, pickerY, pickerW, pickerH, 7.0f, applyAlpha(0x99111318, aK), applyAlpha(0x22FFFFFF, aK), 1.0f);

                            float[] hsb = col.getHSB();
                            float hue = hsb[0];
                            float sat = hsb[1];
                            float bri = hsb[2];
                            int alphaVal = col.getAlpha();

                            int svX = pickerX + 8;
                            int svY = pickerY + 8;
                            int svW = pickerW - 16;
                            int svH = 52;
                            int hueColor = 0xFF000000 | (java.awt.Color.HSBtoRGB(hue, 1.0f, 1.0f) & 0x00FFFFFF);

                            Render2D.drawRoundedGradientRect(extractor, svX, svY, svW, svH, 5.0f, applyAlpha(0xFFFFFFFF, aK), applyAlpha(hueColor, aK), 0, 0, 0.0f, false);
                            Render2D.drawRoundedGradientRect(extractor, svX, svY, svW, svH, 5.0f, 0x00000000, applyAlpha(0xFF000000, aK), applyAlpha(0x33FFFFFF, aK), applyAlpha(0x33FFFFFF, aK), 1.0f, true);

                            float curX = svX + sat * svW;
                            float curY = svY + (1.0f - bri) * svH;
                            Render2D.drawCircleSdf(extractor, curX, curY, 4.5f, applyAlpha(0xFF000000, aK));
                            Render2D.drawCircleSdf(extractor, curX, curY, 3.2f, applyAlpha(0xFFFFFFFF, aK));

                            int barX = pickerX + 8;
                            int barW = pickerW - 16;
                            int hueBarY = pickerY + 66;
                            int redCap = applyAlpha(0xFFFF0000, aK);
                            Render2D.drawRoundedRect(extractor, barX, hueBarY, 6.0f, 6.0f, 3.0f, redCap);
                            Render2D.drawRoundedRect(extractor, barX + barW - 6.0f, hueBarY, 6.0f, 6.0f, 3.0f, redCap);
                            int segments = 6;
                            float innerW = barW - 6.0f;
                            float segW = innerW / segments;
                            for (int s = 0; s < segments; s++) {
                                float h0 = (float) s / (float) segments;
                                float h1 = (float) (s + 1) / (float) segments;
                                int c0 = java.awt.Color.HSBtoRGB(h0, 1.0f, 1.0f);
                                int c1 = java.awt.Color.HSBtoRGB(h1, 1.0f, 1.0f);
                                Render2D.drawRoundedGradientRect(extractor, barX + 3.0f + s * segW, hueBarY, segW + 0.5f, 6.0f, 0.0f, applyAlpha(c0, aK), applyAlpha(c1, aK), 0, 0, 0.0f, false);
                            }
                            int hueKnobX = barX + (int) Math.round(barW * hue);
                            Render2D.drawRoundedRect(extractor, hueKnobX - 2, hueBarY - 2, 5, 10, 2.5f, applyAlpha(0xFFFFFFFF, aK));

                            int alphaBarY = pickerY + 78;
                            int pureRgb = col.getRGB() & 0x00FFFFFF;
                            Render2D.drawRoundedGradientRect(extractor, barX, alphaBarY, barW, 6.0f, 3.0f, applyAlpha(0x22000000 | pureRgb, aK), applyAlpha(0xFF000000 | pureRgb, aK), applyAlpha(0x22FFFFFF, aK), applyAlpha(0x22FFFFFF, aK), 0.75f, false);
                            int alphaKnobX = barX + (int) Math.round(barW * (alphaVal / 255.0f));
                            Render2D.drawRoundedRect(extractor, alphaKnobX - 2, alphaBarY - 2, 5, 10, 2.5f, applyAlpha(0xFFFFFFFF, aK));

                            if (p >= 0.6f && draggingColorSetting == col) {
                                if (draggingColorBar == 3) {
                                    float newSat = (float) Math.max(0.0, Math.min(1.0, (mouseX - svX) / (double) svW));
                                    float newBri = (float) Math.max(0.0, Math.min(1.0, 1.0 - (mouseY - svY) / (double) svH));
                                    col.setFromHSB(hue, newSat, newBri);
                                    onSettingChanged();
                                } else if (draggingColorBar == 1) {
                                    float newHue = (float) Math.max(0.0, Math.min(1.0, (mouseX - barX) / (double) barW));
                                    col.setFromHSB(newHue, sat, bri);
                                    onSettingChanged();
                                } else if (draggingColorBar == 2) {
                                    int newAlpha = (int) Math.round(255.0 * Math.max(0.0, Math.min(1.0, (mouseX - barX) / (double) barW)));
                                    col.setValue(new java.awt.Color(col.getRed(), col.getGreen(), col.getBlue(), newAlpha));
                                    onSettingChanged();
                                }
                            }

                            int footerY = pickerY + 91;
                            Render2D.drawCircleSdf(extractor, barX + 5.0f, footerY + 4.0f, 4.0f, applyAlpha(col.getRGB(), aK));
                            String hexStr = col.getHex();
                            extractor.text(this.font, styledBold(hexStr), barX + 14, footerY, applyAlpha(TEXT_MUTED, aK), false);
                            String alphaStr = Math.round((alphaVal / 255.0f) * 100.0f) + "%";
                            int aw = this.font.width(styled(alphaStr));
                            extractor.text(this.font, styled(alphaStr), barX + barW - aw, footerY, applyAlpha(TEXT_DIM, aK), false);

                            setY += pickerH + 8;
                        }

                    } else if (sSetting instanceof ButtonSetting btn) {
                        boolean hov = p >= 0.6f && mouseX >= rightX + 12 && mouseX <= rightX + fullW - 12 && mouseY >= setY && mouseY <= setY + 22;
                        Render2D.drawRoundedRect(extractor, intX + 12 + offXK, setY, fullW - 24, 22, 6.0f, applyAlpha(hov ? MOD_GRAD_TOP : ACCENT_PILL, aK));
                        int bw = this.font.width(styledBold(btn.getName()));
                        extractor.text(this.font, styledBold(btn.getName()), (int) (intX + 12 + offXK + (fullW - 24 - bw) / 2), setY + 7, applyAlpha(hov ? 0xFF0E1118 : 0xFFFFFFFF, aK), false);
                        setY += 26;

                    } else if (sSetting instanceof KeySetting ks) {
                        boolean isBinding = (bindingKeySetting == ks);
                        boolean hov = p >= 0.6f && mouseX >= rightX + 12 && mouseX <= rightX + fullW - 12 && mouseY >= setY && mouseY <= setY + 22;
                        if (hov || isBinding) {
                            Render2D.drawRoundedRect(extractor, intX + 12 + offXK, setY, fullW - 24, 22, 6.0f, applyAlpha(isBinding ? ACCENT_PILL : CARD_HOVER, aK));
                        }

                        extractor.text(this.font, styled(ks.getName()), (int) (intX + 18 + offXK), setY + 7, applyAlpha(TEXT_MUTED, aK), false);
                        String kName = isBinding ? "..." : "[" + ks.getKeyName() + "]";
                        int kw = this.font.width(styledBold(kName));
                        extractor.text(this.font, styledBold(kName), (int) (intX + fullW - 20 - kw + offXK), setY + 7, applyAlpha(isBinding ? 0xFFFFFFFF : MOD_GRAD_TOP, aK), false);
                        setY += 26;
                    }

                    k++;
                }

                if (hasConfigurableSettings(drawerModule)) {
                    setY += 8;
                    delayK = Math.min(0.04f * k, 0.15f);
                    localK = Math.max(0.0f, Math.min(1.0f, (pEff - 0.15f - delayK) / 0.50f));
                    easeK = Render2D.easeOutCubic(localK);
                    aK = easeK * fade;
                    offXK = (1.0f - easeK) * 6.0f;

                    long nowTime = System.currentTimeMillis();
                    boolean isResetShaking = (nowTime - resetShakeStartTime) < 300;
                    int shakeOffset = 0;
                    if (isResetShaking) {
                        double elapsed = (nowTime - resetShakeStartTime) / 1000.0;
                        shakeOffset = (int) Math.round(Math.sin(elapsed * 45.0) * 4.0);
                    }

                    boolean isPendingConfirm = (resetConfirmModule == drawerModule && (nowTime - resetConfirmTime) < 3000);
                    boolean hov = p >= 0.6f && mouseX >= rightX + 14 && mouseX <= rightX + fullW - 14 && mouseY >= setY && mouseY <= setY + 24;

                    int btnBg = isPendingConfirm ? 0x33FF4444 : (hov ? 0x22FFFFFF : 0x11FFFFFF);
                    Render2D.drawRoundedRect(extractor, intX + 14 + offXK + shakeOffset, setY, fullW - 28, 24, 6.0f, applyAlpha(btnBg, aK));

                    String btnText = isPendingConfirm ? "Click again to confirm" : "Reset Settings";
                    int textCol = isPendingConfirm ? 0xFFFF6666 : (hov ? 0xFFFFFFFF : 0xAAFFFFFF);
                    int tw = this.font.width(styledBold(btnText));
                    extractor.text(this.font, styledBold(btnText), (int) (intX + (fullW - tw) / 2.0f + offXK + shakeOffset), setY + 7, applyAlpha(textCol, aK), false);

                    setY += 32;
                }
            } finally {
                extractor.disableScissor();
            }
        } finally {
            extractor.disableScissor();
        }
    }

    private static int applyAlpha(int color, float alphaFactor) {
        int a = (color >>> 24) & 0xFF;
        int newA = Math.max(0, Math.min(255, Math.round(a * alphaFactor)));
        return (newA << 24) | (color & 0x00FFFFFF);
    }

    private List<Module> getFilteredModules() {
        List<Module> all = FallbackCguiClient.INSTANCE.moduleManager.getModules();
        List<Module> filtered = new ArrayList<>();
        String filter = searchFilter.toLowerCase().trim();

        for (Module m : all) {
            if (!filter.isEmpty()) {
                if (m.getName().toLowerCase().contains(filter) || m.getDescription().toLowerCase().contains(filter)) {
                    filtered.add(m);
                }
            } else {
                if (m.getCategory() == selectedCategory) {
                    filtered.add(m);
                }
            }
        }
        return filtered;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        int button = event.button();

        int totalH = 300;
        int leftW = 140;
        int centerW = 270;
        int rightW = 230;

        int iw = (int) Math.round(islandWidth);
        int ix = (this.width - iw) / 2;
        int iy = 14;
        int ih = 30;

        if (mx >= ix && mx <= ix + iw && my >= iy && my <= iy + ih) {
            if (!searchFilter.isEmpty() && mx >= ix + iw - 20) {
                searchFilter = "";
                searchFocused = false;
            } else {
                searchFocused = true;
            }
            targetCenterScroll = 0;
            centerScroll = 0;
            return true;
        } else {
            searchFocused = false;
        }

        if (mx >= leftX && mx <= leftX + leftW && my >= leftY && my <= leftY + totalH) {
            int themeBtnY = (int) leftY + totalH - 42;
            if (mx >= leftX + 10 && mx <= leftX + leftW - 10 && my >= themeBtnY && my <= themeBtnY + 30) {
                showingThemes = true;
                expandedModule = null;
                searchFilter = "";
                return true;
            }

            int catY = (int) leftY + 16;
            for (Category cat : Category.values()) {
                if (mx >= leftX + 10 && mx <= leftX + leftW - 10 && my >= catY && my <= catY + 30) {
                    showingThemes = false;
                    selectedCategory = cat;
                    searchFilter = "";
                    targetCenterScroll = 0;
                    return true;
                }
                catY += 36;
            }
        }

        if (showingThemes) {
            int padX = 24;
            int listTop = (int) centerY + 56;
            int listBottom = (int) centerY + totalH - 16;
            if (mx >= centerX && mx <= centerX + centerW + rightW + 14 && my >= listTop && my <= listBottom) {
                int cols = 3;
                int gapX = 14;
                int gapY = 14;
                int usableW = (int) (centerW + rightW + 14) - padX * 2;
                int cardW = (usableW - (cols - 1) * gapX) / cols;
                int cardH = 72;

                List<Theme> themes = ThemeManager.INSTANCE.getThemes();
                for (int i = 0; i < themes.size(); i++) {
                    int col = i % cols;
                    int row = i / cols;
                    int cx = (int) centerX + padX + col * (cardW + gapX);
                    int cy = listTop + 6 + row * (cardH + gapY) + (int) Math.round(themeScroll);

                    if (mx >= cx && mx <= cx + cardW && my >= cy && my <= cy + cardH) {
                        ThemeManager.INSTANCE.setActiveTheme(i);
                        updateThemeColors();
                        onSettingChanged();
                        return true;
                    }
                }
            }
            return true;
        }

        if (mx >= centerX && mx <= centerX + centerW && my >= centerY && my <= centerY + totalH) {
            int listTop = (int) centerY + 36;
            int curY = listTop + 4 + (int) Math.round(centerScroll);
            for (Module m : getFilteredModules()) {
                if (mx >= centerX + 10 && mx <= centerX + centerW - 10 && my >= curY && my <= curY + 28) {
                    if (m.getName().equalsIgnoreCase("ClickGUI")) {
                        clickGuiShakeStartTime = System.currentTimeMillis();
                        SoundUtil.playDeniedSound();
                        return true;
                    }
                    if (button == 0) {
                        m.toggle();
                        
                    } else if (button == 1) {
                        if (expandedModule == m) {
                            expandedModule = null;
                        } else {
                            expandedModule = m;
                            targetRightScroll = 0;
                        }
                    }
                    return true;
                }
                curY += 32;
            }
        }

        if (drawerModule != null && drawerProgress >= 0.6 && mx >= rightX && mx <= rightX + rightW && my >= rightY && my <= rightY + totalH) {
            int setY = (int) rightY + 16 + (int) Math.round(rightScroll);

            if (mx >= rightX + 12 && mx <= rightX + rightW - 12 && my >= setY && my <= setY + 20) {
                bindingModule = drawerModule;
                editingStringSetting = null;
                return true;
            }
            setY += 26;

            for (Setting<?> s : drawerModule.getSettings()) {
                if (!s.isVisible()) continue;

                if (s instanceof BooleanSetting bool) {
                    if (mx >= rightX + 12 && mx <= rightX + rightW - 12 && my >= setY && my <= setY + 22) {
                        bool.setValue(!bool.getValue());
                        onSettingChanged();
                        return true;
                    }
                    setY += 26;

                } else if (s instanceof NumberSetting num) {
                    int barX = (int) rightX + 18;
                    int barY = setY + 14;
                    int barW = rightW - 36;
                    if (mx >= barX && mx <= barX + barW && my >= barY - 4 && my <= barY + 12) {
                        draggingNumberSetting = num;
                        double dragPct = Math.max(0.0, Math.min(1.0, (mx - barX) / (double) barW));
                        double val = num.getMin() + dragPct * (num.getMax() - num.getMin());
                        num.setValue(Math.round(val * 100.0) / 100.0);
                        onSettingChanged();
                        return true;
                    }
                    setY += 30;

                } else if (s instanceof RangeSetting rng) {
                    int barX = (int) rightX + 18;
                    int barY = setY + 14;
                    int barW = rightW - 36;
                    if (mx >= barX && mx <= barX + barW && my >= barY - 4 && my <= barY + 12) {
                        double pctLow = Math.max(0.0, Math.min(1.0, (rng.getLow() - rng.getMin()) / (rng.getMax() - rng.getMin())));
                        double pctHigh = Math.max(0.0, Math.min(1.0, (rng.getHigh() - rng.getMin()) / (rng.getMax() - rng.getMin())));
                        int minX = barX + (int) Math.round(barW * pctLow);
                        int maxX = barX + (int) Math.round(barW * pctHigh);

                        draggingRangeSetting = rng;
                        if (minX == maxX) {
                            draggingRangeHigh = (mx >= minX);
                        } else {
                            draggingRangeHigh = Math.abs(mx - maxX) < Math.abs(mx - minX);
                        }

                        double dragPct = Math.max(0.0, Math.min(1.0, (mx - barX) / (double) barW));
                        double val = rng.getMin() + dragPct * (rng.getMax() - rng.getMin());
                        val = Math.round(val * 100.0) / 100.0;
                        if (draggingRangeHigh) {
                            if (val < rng.getLow()) {
                                rng.setLow(val);
                            }
                            rng.setHigh(val);
                        } else {
                            if (val > rng.getHigh()) {
                                rng.setHigh(val);
                            }
                            rng.setLow(val);
                        }
                        onSettingChanged();
                        return true;
                    }
                    setY += 30;

                } else if (s instanceof ModeSetting mode) {
                    if (mx >= rightX + 12 && mx <= rightX + rightW - 12 && my >= setY && my <= setY + 22) {
                        mode.cycle();
                        onSettingChanged();
                        return true;
                    }
                    setY += 26;

                } else if (s instanceof StringSetting str) {
                    if (mx >= rightX + 12 && mx <= rightX + rightW - 12 && my >= setY && my <= setY + 22) {
                        editingStringSetting = (editingStringSetting == str) ? null : str;
                        return true;
                    }
                    setY += 26;

                } else if (s instanceof ColorSetting col) {
                    if (mx >= rightX + 12 && mx <= rightX + rightW - 12 && my >= setY && my <= setY + 22) {
                        col.toggleExpanded();
                        return true;
                    }
                    setY += 26;

                    if (col.isExpanded()) {
                        int pickerX = (int) rightX + 14;
                        int pickerW = rightW - 28;
                        int pickerY = setY;
                        int pickerH = 104;

                        if (mx >= pickerX && mx <= pickerX + pickerW && my >= pickerY && my <= pickerY + pickerH) {
                            int svX = pickerX + 8;
                            int svY = pickerY + 8;
                            int svW = pickerW - 16;
                            int svH = 52;
                            if (mx >= svX && mx <= svX + svW && my >= svY && my <= svY + svH) {
                                draggingColorSetting = col;
                                draggingColorBar = 3;
                                float[] hsb = col.getHSB();
                                float newSat = (float) Math.max(0.0, Math.min(1.0, (mx - svX) / (double) svW));
                                float newBri = (float) Math.max(0.0, Math.min(1.0, 1.0 - (my - svY) / (double) svH));
                                col.setFromHSB(hsb[0], newSat, newBri);
                                onSettingChanged();
                                return true;
                            }

                            int barX = pickerX + 8;
                            int barW = pickerW - 16;
                            int hueBarY = pickerY + 66;
                            if (my >= hueBarY - 4 && my <= hueBarY + 10 && mx >= barX && mx <= barX + barW) {
                                draggingColorSetting = col;
                                draggingColorBar = 1;
                                float pct = (float) Math.max(0.0, Math.min(1.0, (mx - barX) / (double) barW));
                                float[] hsb = col.getHSB();
                                col.setFromHSB(pct, hsb[1], hsb[2]);
                                onSettingChanged();
                                return true;
                            }

                            int alphaBarY = pickerY + 78;
                            if (my >= alphaBarY - 4 && my <= alphaBarY + 10 && mx >= barX && mx <= barX + barW) {
                                draggingColorSetting = col;
                                draggingColorBar = 2;
                                int newAlpha = (int) Math.round(255.0 * Math.max(0.0, Math.min(1.0, (mx - barX) / (double) barW)));
                                col.setValue(new java.awt.Color(col.getRed(), col.getGreen(), col.getBlue(), newAlpha));
                                onSettingChanged();
                                return true;
                            }

                            return true;
                        }
                        setY += pickerH + 8;
                    }

                } else if (s instanceof ButtonSetting btn) {
                    if (mx >= rightX + 12 && mx <= rightX + rightW - 12 && my >= setY && my <= setY + 22) {
                        btn.getValue().run();
                        return true;
                    }
                    setY += 26;

                } else if (s instanceof KeySetting ks) {
                    if (mx >= rightX + 12 && mx <= rightX + rightW - 12 && my >= setY && my <= setY + 22) {
                        bindingKeySetting = (bindingKeySetting == ks) ? null : ks;
                        return true;
                    }
                    setY += 26;
                }
            }

            if (hasConfigurableSettings(drawerModule)) {
                setY += 8;
                if (mx >= rightX + 14 && mx <= rightX + rightW - 14 && my >= setY && my <= setY + 24) {
                    long nowTime = System.currentTimeMillis();
                    boolean isPendingConfirm = (resetConfirmModule == drawerModule && (nowTime - resetConfirmTime) < 3000);
                    if (isPendingConfirm) {
                        for (Setting<?> s : drawerModule.getSettings()) {
                            s.reset();
                        }
                        onSettingChanged();
                        SoundUtil.playToggleSound(true);
                        resetConfirmModule = null;
                        resetConfirmTime = 0;
                    } else {
                        resetConfirmModule = drawerModule;
                        resetConfirmTime = nowTime;
                        resetShakeStartTime = nowTime;
                        SoundUtil.playDeniedSound();
                    }
                    return true;
                }
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    private void onSettingChanged() {
        
        
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        draggingPane = 0;
        draggingNumberSetting = null;
        draggingRangeSetting = null;
        draggingColorSetting = null;
        draggingColorBar = 0;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (showingThemes) {
            targetThemeScroll += verticalAmount * 28;
            return true;
        }

        int totalH = 300;
        int centerW = 270;
        int rightW = 230;

        float paneX = (float) (centerX + (rightX - centerX) * drawerProgress);
        int currentRightX = (int) Math.round(paneX);

        if (mouseX >= centerX && mouseX <= centerX + centerW && mouseY >= centerY && mouseY <= centerY + totalH) {
            int contentH = getFilteredModules().size() * 32;
            int visibleH = totalH - 46;
            if (contentH > visibleH) {
                targetCenterScroll += verticalAmount * 28;
                double maxScroll = -(contentH - visibleH + 12);
                if (targetCenterScroll > 0) targetCenterScroll = 0;
                if (targetCenterScroll < maxScroll) targetCenterScroll = maxScroll;
            } else {
                targetCenterScroll = 0;
            }
            return true;
        }

        if (drawerModule != null && drawerProgress > 0.5 && mouseX >= currentRightX && mouseX <= currentRightX + rightW && mouseY >= rightY && mouseY <= rightY + totalH) {
            int chkY = (int) rightY + 38 + (int) Math.round(rightScroll);

            for (Setting<?> s : drawerModule.getSettings()) {
                if (!s.isVisible()) continue;
                if (s instanceof NumberSetting num) {
                    chkY += 30;
                } else if (s instanceof RangeSetting) {
                    chkY += 30;
                } else if (s instanceof ColorSetting cs && cs.isExpanded()) {
                    chkY += 104;
                } else {
                    chkY += 26;
                }
            }

            int contentH = 26 + (drawerModule.getSettings().isEmpty() ? 0 : 36);
            for (Setting<?> s : drawerModule.getSettings()) {
                if (s instanceof ColorSetting cs && cs.isExpanded()) {
                    contentH += 104;
                } else if (s instanceof NumberSetting || s instanceof RangeSetting) {
                    contentH += 30;
                } else {
                    contentH += 26;
                }
            }
            int visibleH = totalH - 46;
            if (contentH > visibleH) {
                targetRightScroll += verticalAmount * 28;
                double maxScroll = -(contentH - visibleH + 12);
                if (targetRightScroll > 0) targetRightScroll = 0;
                if (targetRightScroll < maxScroll) targetRightScroll = maxScroll;
            }
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        int key = keyEvent.key();

        if (searchFocused) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) {
                searchFocused = false;
                return true;
            } else if (key == GLFW.GLFW_KEY_BACKSPACE) {
                if (!searchFilter.isEmpty()) {
                    searchFilter = searchFilter.substring(0, searchFilter.length() - 1);
                    targetCenterScroll = 0;
                    centerScroll = 0;
                }
                return true;
            } else if (key == GLFW.GLFW_KEY_MINUS) {
                boolean shift = (keyEvent.modifiers() & GLFW.GLFW_MOD_SHIFT) != 0;
                searchFilter += shift ? "_" : "-";
                targetCenterScroll = 0;
                centerScroll = 0;
                return true;
            } else {
                String name = GLFW.glfwGetKeyName(key, keyEvent.scancode());
                if (name != null && name.length() == 1) {
                    boolean shift = (keyEvent.modifiers() & GLFW.GLFW_MOD_SHIFT) != 0;
                    if ("-".equals(name) && shift) {
                        searchFilter += "_";
                    } else {
                        searchFilter += shift ? name.toUpperCase() : name.toLowerCase();
                    }
                    targetCenterScroll = 0;
                    centerScroll = 0;
                    return true;
                }
            }
        }

        if (editingStringSetting != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) {
                editingStringSetting = null;
                
                return true;
            } else if (key == GLFW.GLFW_KEY_BACKSPACE) {
                String cur = editingStringSetting.getValue();
                if (!cur.isEmpty()) {
                    editingStringSetting.setValue(cur.substring(0, cur.length() - 1));
                }
                return true;
            } else if (key == GLFW.GLFW_KEY_MINUS) {
                boolean shift = (keyEvent.modifiers() & GLFW.GLFW_MOD_SHIFT) != 0;
                editingStringSetting.setValue(editingStringSetting.getValue() + (shift ? "_" : "-"));
                return true;
            } else {
                String name = GLFW.glfwGetKeyName(key, keyEvent.scancode());
                if (name != null && name.length() == 1) {
                    boolean shift = (keyEvent.modifiers() & GLFW.GLFW_MOD_SHIFT) != 0;
                    String addChar = ("-".equals(name) && shift) ? "_" : (shift ? name.toUpperCase() : name.toLowerCase());
                    editingStringSetting.setValue(editingStringSetting.getValue() + addChar);
                    return true;
                }
            }
        }

        if (bindingKeySetting != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_BACKSPACE) {
                bindingKeySetting.setKey(GLFW.GLFW_KEY_UNKNOWN);
            } else {
                bindingKeySetting.setKey(key);
            }
            bindingKeySetting = null;
            onSettingChanged();
            return true;
        }

        if (bindingModule != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_BACKSPACE) {
                if (!"ClickGUI".equalsIgnoreCase(bindingModule.getName())) {
                    bindingModule.setKey(GLFW.GLFW_KEY_UNKNOWN);
                }
            } else {
                bindingModule.setKey(key);
            }
            bindingModule = null;
            
            return true;
        }

        if (key == GLFW.GLFW_KEY_ESCAPE) {
            this.onClose();
            return true;
        }

        return super.keyPressed(keyEvent);
    }

    private String getKeyName(int key) {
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

