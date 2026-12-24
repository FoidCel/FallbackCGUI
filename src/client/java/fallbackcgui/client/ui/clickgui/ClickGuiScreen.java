package fallbackcgui.client.ui.clickgui;

import fallbackcgui.client.FallbackCguiClient;
import fallbackcgui.client.module.Category;
import fallbackcgui.client.module.Module;
import fallbackcgui.client.module.settings.*;
import fallbackcgui.client.ui.render.Render2D;
import fallbackcgui.client.ui.theme.Theme;
import fallbackcgui.client.ui.theme.ThemeManager;
import fallbackcgui.client.utils.SoundUtil;

import static fallbackcgui.client.ui.render.Render2D.applyAlpha;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

    private int dragBarX = 0;
    private int dragBarW = 1;
    private int dragSvX = 0;
    private int dragSvY = 0;
    private int dragSvW = 1;
    private int dragSvH = 1;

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
    private static final class AnimState {
        float hover;
        float enable;
        AnimState(float hover, float enable) {
            this.hover = hover;
            this.enable = enable;
        }
    }

    private static final class StyledEntry {
        final Component comp;
        int width = -1;
        StyledEntry(Component comp) {
            this.comp = comp;
        }
    }

    private static final Component[] ASCII_CHARS = new Component[128];
    private static final int[] ASCII_WIDTHS = new int[128];
    private static boolean asciiWidthsInit = false;
    private static final LinkedHashMap<String, StyledEntry> STYLED_CACHE = new LinkedHashMap<>(512, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, StyledEntry> eldest) {
            return size() > 512;
        }
    };

    static {
        for (int i = 0; i < 128; i++) {
            ASCII_CHARS[i] = Component.literal(String.valueOf((char) i)).setStyle(FONT_STYLE);
        }
    }

    private float[] catHover = new float[Category.values().length];
    private final Map<Module, AnimState> modAnimMap = new IdentityHashMap<>();
    private final List<Module> filteredCache = new ArrayList<>();
    private Category cachedFilterCat = null;
    private String cachedFilterStr = null;
    private int cachedModuleCount = -1;
    private int lastThemeIndex = -1;
    private float frameTime = 0.0f;
    private float frameDecay20 = 0.25f;

    private boolean showingThemes = false;
    private boolean leftPaneHidden = false;
    private double leftPaneProgress = 1.0;
    private double leftPaneVelocity = 0.0;
    private long lastHeaderClickTime = 0L;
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
        int idx = ThemeManager.INSTANCE.getActiveIndex();
        if (idx == lastThemeIndex) return;
        lastThemeIndex = idx;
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
        updateThemeColors();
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

    private void clearTransientState() {
        lastHeaderClickTime = 0L;
        bindingModule = null;
        bindingKeySetting = null;
        editingStringSetting = null;
        searchFocused = false;
        draggingNumberSetting = null;
        draggingRangeSetting = null;
        draggingColorSetting = null;
        draggingColorBar = 0;
        resetConfirmModule = null;
        resetConfirmTime = 0;
    }

    @Override
    public void onClose() {
        clearTransientState();
        super.onClose();
    }

    @Override
    public void removed() {
        clearTransientState();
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

    @Override
    protected void init() {
        super.init();
        updateLayout();
    }

    private float getUiScale() {
        Minecraft mc = Minecraft.getInstance();
        float mcScale = (mc != null && mc.getWindow() != null) ? (float) mc.getWindow().getGuiScale() : 2.0f;
        if (mcScale <= 0.0f) mcScale = 1.0f;
        float target = (mcScale < 2.0f) ? 2.0f : 1.0f;
        float maxW = Math.max(0.25f, (this.width - 16.0f) / 668.0f);
        float maxH = Math.max(0.25f, (this.height - 64.0f) / 300.0f);
        return Math.min(target, Math.min(maxW, maxH));
    }

    private int virtualWidth(float uiScale) {
        return Math.max(1, Math.round(this.width / uiScale));
    }

    private int virtualHeight(float uiScale) {
        return Math.max(1, Math.round(this.height / uiScale));
    }

    private void updateLayout() {
        updateLayout(getUiScale());
    }

    private void updateLayout(float uiScale) {
        int vw = virtualWidth(uiScale);
        int vh = virtualHeight(uiScale);
        int totalH = 300;
        int leftW = 140;
        int centerW = 270;
        int rightW = 230;
        int baseY = Math.max(50, (vh - totalH) / 2);
        double rp = Math.max(0.0, Math.min(1.0, drawerProgress));
        double cx = (vw - centerW) / 2.0 - 29.0 * rp;
        if (cx - 14 - leftW < 6.0) {
            cx = 6.0 + leftW + 14;
        }
        if (cx + centerW + 14 + rightW > vw - 6.0) {
            cx = Math.max(6.0, vw - 6.0 - rightW - 14 - centerW);
        }
        centerX = cx;
        centerY = baseY;
        leftX = centerX - 14 - leftW;
        leftY = baseY;
        rightX = centerX + centerW + 14;
        rightY = baseY;
    }

    private StyledEntry styledEntry(String text) {
        String safe = text != null ? text : "";
        StyledEntry entry = STYLED_CACHE.get(safe);
        if (entry == null) {
            entry = new StyledEntry(Component.literal(safe).setStyle(FONT_STYLE));
            STYLED_CACHE.put(safe, entry);
        }
        return entry;
    }

    private Component styled(String text) {
        return styledEntry(text).comp;
    }

    private int styledWidth(String text) {
        StyledEntry entry = styledEntry(text);
        if (entry.width < 0 && this.font != null) {
            entry.width = this.font.width(entry.comp);
        }
        return Math.max(0, entry.width);
    }

    private Component styledBold(String text) {
        return styled(text);
    }

    private void drawGradientText(GuiGraphicsExtractor extractor, String text, int startX, int y, int color1, int color2, float time, float speed, float charDelay, boolean bold) {
        if (text == null || text.isEmpty()) return;
        if (!asciiWidthsInit && this.font != null) {
            for (int i = 0; i < 128; i++) {
                ASCII_WIDTHS[i] = this.font.width(ASCII_CHARS[i]);
            }
            asciiWidthsInit = true;
        }
        int curX = startX;
        for (int i = 0, len = text.length(); i < len; i++) {
            char c = text.charAt(i);
            float phase = time * speed - i * charDelay;
            float frac = (float) (Math.sin(phase) + 1.0) * 0.5f;
            int chCol = Render2D.interpolateColor(color1, color2, frac);
            if (c < 128) {
                extractor.text(this.font, ASCII_CHARS[c], curX, y, chCol, false);
                curX += ASCII_WIDTHS[c];
            } else {
                Component chComp = styled(String.valueOf(c));
                extractor.text(this.font, chComp, curX, y, chCol, false);
                curX += this.font.width(chComp);
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float delta) {
        if (this.font == null) return;
        float uiScale = getUiScale();
        int vw = virtualWidth(uiScale);
        int vMouseX = Math.round(mouseX / uiScale);
        int vMouseY = Math.round(mouseY / uiScale);

        Render2D.beginFrame(uiScale);
        updateThemeColors();
        long now = System.nanoTime();
        if (lastNanos == 0) lastNanos = now;
        double dt = Math.max(0.0, Math.min(0.05, (now - lastNanos) / 1_000_000_000.0));
        lastNanos = now;
        frameDt = dt;
        frameTime = (float) ((now - START_NANOS) / 1_000_000_000.0);
        frameDecay20 = (float) (1.0 - Math.exp(-20.0 * dt));

        int totalH = 300;
        int leftW = 140;
        int centerW = 270;
        int rightW = 230;

        double targetLeft = leftPaneHidden ? 0.0 : 1.0;
        double wLeftSpring = leftPaneHidden ? 24.0 : 18.0;
        double deltaLeft = leftPaneProgress - targetLeft;
        double tempLeft = (leftPaneVelocity + wLeftSpring * deltaLeft) * dt;
        double eLeft = Math.exp(-wLeftSpring * dt);
        leftPaneProgress = targetLeft + (deltaLeft + tempLeft) * eLeft;
        leftPaneVelocity = (leftPaneVelocity - wLeftSpring * tempLeft) * eLeft;
        if (Math.abs(leftPaneProgress - targetLeft) < 0.0005 && Math.abs(leftPaneVelocity) < 0.005) {
            leftPaneProgress = targetLeft;
            leftPaneVelocity = 0.0;
        }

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

        updateLayout(uiScale);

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
                rightScroll = 0.0;
                targetRightScroll = 0.0;
            }
        } else if (drawerProgress <= 0.0005) {
            drawerModule = null;
        }

        float pClamped = Math.max(0.0f, Math.min(1.0f, (float) drawerProgress));
        float paneX = (float) (rightX - FADE_SLIDE * (1.0f - pClamped));
        float paneY = (float) rightY;

        float lpClamped = Math.max(0.0f, Math.min(1.0f, (float) leftPaneProgress));
        float leftDrawX = (float) (leftX + FADE_SLIDE * (1.0f - lpClamped));

        var pose = extractor.pose();
        pose.pushMatrix();
        pose.scale(uiScale, uiScale);
        try {
            renderDynamicIsland(extractor, vw, vMouseX, vMouseY);

            if (showingThemes) {
                renderThemesPage(extractor, (int) centerX, (int) centerY, centerW + rightW + 14, totalH, vMouseX, vMouseY);
                if (leftPaneProgress > 0.0005 || !leftPaneHidden) {
                    renderLeftCategoryPane(extractor, leftDrawX, (float) leftY, leftW, totalH, (int) centerX, vMouseX, vMouseY);
                }
            } else {
                if (drawerProgress > 0.0005 || expandedModule != null) {
                    renderRightSettingsPane(extractor, paneX, paneY, rightW, totalH, (int) centerX + centerW, vw, vMouseX, vMouseY);
                }

                renderCenterModulePane(extractor, (int) centerX, (int) centerY, centerW, totalH, vMouseX, vMouseY);
                if (leftPaneProgress > 0.0005 || !leftPaneHidden) {
                    renderLeftCategoryPane(extractor, leftDrawX, (float) leftY, leftW, totalH, (int) centerX, vMouseX, vMouseY);
                }
            }
        } finally {
            pose.popMatrix();
        }

        super.extractRenderState(extractor, mouseX, mouseY, delta);
    }

    private void renderDynamicIsland(GuiGraphicsExtractor extractor, int viewW, int mouseX, int mouseY) {
        float t = (float) ((System.nanoTime() - START_NANOS) / 1_000_000_000.0);
        float speed = 3.0f;
        float charDelay = 0.35f;

        int searchW = styledWidth("Search");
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
        if (Math.abs(targetIslandWidth - islandWidth) < 0.5) {
            islandWidth = targetIslandWidth;
        }

        int iw = (int) Math.round(islandWidth);
        int ix = (viewW - iw) / 2;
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

    private void renderLeftCategoryPane(GuiGraphicsExtractor extractor, float fx, float fy, int w, int h, int clipRight, int mouseX, int mouseY) {
        float p = Math.max(0.0f, Math.min(1.0f, (float) leftPaneProgress));
        float pFadeClamped = Math.max(0.0f, Math.min(1.0f, p / 0.7f));
        float fade = pFadeClamped * pFadeClamped * (3.0f - 2.0f * pFadeClamped);
        if (fade <= 0.01f) return;

        int scX2 = Math.max(1, clipRight);
        int scY1 = Math.max(0, (int) fy - 10);
        int scY2 = Math.max(scY1 + 1, (int) fy + h + 20);
        extractor.enableScissor(0, scY1, scX2, scY2);
        try {
            int x = Math.round(fx);
            int y = Math.round(fy);
            Render2D.drawRoundedRect(extractor, fx, fy, (float) w, (float) h, 16.0f, applyAlpha(BG_COLOR, fade));

            int startY = y + 16;
            Category[] cats = Category.values();
            float time = frameTime;

            double catTarget = showingThemes ? -100.0 : (selectedCategory.ordinal() * 36.0);
            if (!catSpring.init) catSpring.snap(catTarget);
            catSpring.update(catTarget, 22.0, frameDt);
            double catVisTarget = (!showingThemes && searchFilter.isEmpty()) ? 1.0 : 0.0;
            catVis += (catVisTarget - catVis) * (1.0 - Math.exp(-18.0 * frameDt));
            if (!showingThemes && catVis * fade > 0.01) {
                Render2D.drawSelectionPill(extractor, x + 10, startY + (float) catSpring.pos, w - 20, 30, 8.0f, (float) catVis * fade, false);
            }

            if (catHover.length < cats.length) {
                catHover = new float[cats.length];
            }
            int catY = startY;
            for (int idx = 0; idx < cats.length; idx++) {
                Category cat = cats[idx];
                boolean isHovered = !leftPaneHidden && leftPaneProgress > 0.6 && mouseX >= x + 10 && mouseX <= x + w - 10 && mouseY >= catY && mouseY <= catY + 30;

                float sel = (!showingThemes ? Render2D.smoothstep((float) Math.max(0, 1.0 - Math.abs(catSpring.pos - idx * 36.0) / 36.0)) * (float) catVis : 0.0f);

                catHover[idx] += ((isHovered ? 1.0f : 0.0f) - catHover[idx]) * frameDecay20;

                float washAlpha = catHover[idx] * (1.0f - sel) * fade;
                if (washAlpha > 0.02f) {
                    Render2D.drawRoundedRect(extractor, x + 10, catY, w - 20, 30, 8.0f, applyAlpha(HOVER_WASH, washAlpha));
                }

                int textShiftX = (int) Math.round(3.0f * sel);

                if (!showingThemes && cat == selectedCategory && searchFilter.isEmpty()) {
                    drawGradientText(extractor, cat.getDisplayName(), x + 18 + textShiftX, catY + 10, applyAlpha(GRAD_START, fade), applyAlpha(GRAD_END, fade), time + idx * 0.4f, 2.2f, 0.22f, true);
                } else {
                    int textColor = applyAlpha(Render2D.interpolateColor(
                        Render2D.interpolateColor(TEXT_DIM, TEXT_HOVER, catHover[idx]),
                        0xFFFFFFFF,
                        sel
                    ), fade);
                    extractor.text(this.font, styledBold(cat.getDisplayName()), x + 18 + textShiftX, catY + 10, textColor, false);
                }

                catY += 36;
            }

            int themeY = y + h - 42;
            boolean isThemeHovered = !leftPaneHidden && leftPaneProgress > 0.6 && mouseX >= x + 10 && mouseX <= x + w - 10 && mouseY >= themeY && mouseY <= themeY + 30;
            themeTabHover += ((isThemeHovered ? 1.0f : 0.0f) - themeTabHover) * frameDecay20;

            if (showingThemes) {
                Render2D.drawSelectionPill(extractor, x + 10, themeY, w - 20, 30, 8.0f, fade, false);
            } else if (themeTabHover * fade > 0.02f) {
                Render2D.drawRoundedRect(extractor, x + 10, themeY, w - 20, 30, 8.0f, applyAlpha(HOVER_WASH, themeTabHover * fade));
            }

            float palX = x + 24.0f;
            float palY = themeY + 15.0f;
            int palCol = applyAlpha(showingThemes ? 0xFFFFFFFF : Render2D.interpolateColor(TEXT_DIM, TEXT_HOVER, themeTabHover), fade);
            Theme activeTheme = ThemeManager.INSTANCE.getActiveTheme();
            int c0 = activeTheme.accent();
            int c1 = activeTheme.secondary();
            int c2 = Render2D.interpolateColor(c1, 0xFFFFFFFF, 0.35f);
            Render2D.drawThemeGradientCircle(extractor, palX, palY, 5.2f, time, c0, c1, c2, fade);

            int shiftTheme = showingThemes ? 3 : 0;
            if (showingThemes) {
                drawGradientText(extractor, "Theme", (int)(palX + 12 + shiftTheme), themeY + 10, applyAlpha(GRAD_START, fade), applyAlpha(GRAD_END, fade), time + 1.5f, 2.2f, 0.22f, true);
            } else {
                extractor.text(this.font, styledBold("Theme"), (int)(palX + 12 + shiftTheme), themeY + 10, palCol, false);
            }
        } finally {
            extractor.disableScissor();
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

        long now = System.currentTimeMillis();
        boolean isShaking = (now - clickGuiShakeStartTime) < 300;
        float time = frameTime;

        for (int idx = 0, modCount = mods.size(); idx < modCount; idx++) {
            Module m = mods.get(idx);
            boolean isHovered = mouseX >= x + 10 && mouseX <= x + w - 10 && mouseY >= curY && mouseY <= curY + 28 && mouseY >= listTop && mouseY <= listBottom;

            int shakeOffset = 0;
            if (isShaking && m.getName().equalsIgnoreCase("ClickGUI")) {
                double elapsed = (now - clickGuiShakeStartTime) / 1000.0;
                shakeOffset = (int) Math.round(Math.sin(elapsed * 45.0) * 4.0);
            }

            AnimState anim = modAnimMap.get(m);
            if (anim == null) {
                anim = new AnimState(0.0f, m.isEnabled() ? 1.0f : 0.0f);
                modAnimMap.put(m, anim);
            }
            float targetHov = isHovered ? 1.0f : 0.0f;
            if (Math.abs(targetHov - anim.hover) > 1e-4f) {
                anim.hover += (targetHov - anim.hover) * frameDecay20;
            } else {
                anim.hover = targetHov;
            }
            float nextHover = anim.hover;

            float targetEn = m.isEnabled() ? 1.0f : 0.0f;
            if (Math.abs(targetEn - anim.enable) > 1e-4f) {
                anim.enable += (targetEn - anim.enable) * frameDecay20;
            } else {
                anim.enable = targetEn;
            }
            float enAlpha = anim.enable;

            if (curY + 28 >= listTop && curY <= listBottom) {
                if (enAlpha > 0.01f) {
                    Render2D.drawSelectionPill(extractor, x + 10 + shakeOffset, curY, w - 20, 28, 6.0f, enAlpha, false);
                }

                float washAlpha = nextHover * (1.0f - enAlpha);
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
                            Render2D.interpolateColor(TEXT_DIM, TEXT_HOVER, nextHover),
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

    private void renderRightSettingsPane(GuiGraphicsExtractor extractor, float x, float y, int fullW, int h, int clipLeft, int viewW, int mouseX, int mouseY) {
        if (drawerModule == null) return;

        int scX1 = Math.max(0, clipLeft);
        int scY1 = Math.max(0, (int) y - 10);
        int scX2 = Math.max(scX1 + 1, viewW);
        int scY2 = Math.max(scY1 + 1, (int) y + h + 20);
        extractor.enableScissor(scX1, scY1, scX2, scY2);

        try {
            float p = Math.max(0.0f, Math.min(1.0f, (float) drawerProgress));
            float pEff = Math.min(p, (float) contentProgress);

            float pFadeClamped = Math.max(0.0f, Math.min(1.0f, p / 0.7f));
            float fade = pFadeClamped * pFadeClamped * (3.0f - 2.0f * pFadeClamped);
            int paneFillColor = applyAlpha(BG_COLOR, fade);
            Render2D.drawRoundedRect(extractor, x, y, (float) fullW, (float) h, 16.0f, paneFillColor);

            int listTop = (int) Math.floor(y + 12.0f);
            int listBottom = (int) Math.ceil(y + h - 10.0f);
            extractor.enableScissor(clipLeft, listTop, viewW, listBottom);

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
                    String kName = drawerModule.getKey() == GLFW.GLFW_KEY_UNKNOWN ? "None" : KeySetting.getKeyName(drawerModule.getKey());
                    String kVal = (bindingModule == drawerModule) ? "..." : kName;

                    int keyLabelCol = applyAlpha(TEXT_MUTED, aK);
                    extractor.text(this.font, styled("Keybind"), (int) (intX + 18 + offXK), setY + 4, keyLabelCol, false);
                    int kw = this.font.width(styled(kVal));
                    int kColor = (bindingModule == drawerModule) ? GRAD_START : MOD_GRAD_TOP;
                    extractor.text(this.font, styledBold(kVal), (int) (intX + fullW - 20 - kw + offXK), setY + 4, applyAlpha(kColor, aK), false);
                }
                setY += 26;
                k++;

                List<Setting<?>> settings = drawerModule.getSettings();
                for (int si = 0, sn = settings.size(); si < sn; si++) {
                    Setting<?> sSetting = settings.get(si);
                    if (!sSetting.isVisible()) continue;

                    delayK = Math.min(0.04f * k, 0.15f);
                    localK = Math.max(0.0f, Math.min(1.0f, (pEff - 0.15f - delayK) / 0.50f));
                    easeK = Render2D.easeOutCubic(localK);
                    aK = easeK * fade;
                    offXK = (1.0f - easeK) * 6.0f;

                    if (aK < 0.02f) {
                        if (sSetting instanceof BooleanSetting) setY += 26;
                        else if (sSetting instanceof NumberSetting || sSetting instanceof RangeSetting) setY += 30;
                        else if (sSetting instanceof ColorSetting cs && cs.isExpanded()) setY += 138;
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
                        String valStr = num.getDisplayString();
                        int valW = this.font.width(styled(valStr));
                        extractor.text(this.font, styledBold(valStr), (int) (intX + fullW - 20 - valW + offXK), setY + 2, applyAlpha(MOD_GRAD_TOP, aK), false);

                        int barX = (int) (intX + 18 + offXK);
                        int barY = setY + 16;
                        int barW = fullW - 36;
                        Render2D.drawPill(extractor, barX, barY, barW, 4, applyAlpha(0x33FFFFFF, aK));

                        double numSpan = num.getMax() - num.getMin();
                        double pct = numSpan > 0.0 ? Math.max(0.0, Math.min(1.0, (num.getValue() - num.getMin()) / numSpan)) : 0.0;
                        int fillW = (int) Math.round(barW * pct);
                        if (fillW > 0) {
                            Render2D.drawPill(extractor, barX, barY, fillW, 4, applyAlpha(MOD_GRAD_TOP, aK));
                        }
                        Render2D.drawRoundedRect(extractor, barX + fillW - 4, barY - 3, 8, 10, 4.0f, applyAlpha(0xFFFFFFFF, aK));

                        setY += 30;

                    } else if (sSetting instanceof RangeSetting rng) {
                        extractor.text(this.font, styled(rng.getName()), (int) (intX + 18 + offXK), setY + 2, applyAlpha(TEXT_MUTED, aK), false);
                        String valStr = rng.getDisplayString();
                        int valW = this.font.width(styled(valStr));
                        extractor.text(this.font, styledBold(valStr), (int) (intX + fullW - 20 - valW + offXK), setY + 2, applyAlpha(MOD_GRAD_TOP, aK), false);

                        int barX = (int) (intX + 18 + offXK);
                        int barY = setY + 16;
                        int barW = fullW - 36;
                        Render2D.drawPill(extractor, barX, barY, barW, 4, applyAlpha(0x33FFFFFF, aK));

                        double rngSpan = rng.getMax() - rng.getMin();
                        double pctLow = rngSpan > 0.0 ? Math.max(0.0, Math.min(1.0, (rng.getLow() - rng.getMin()) / rngSpan)) : 0.0;
                        double pctHigh = rngSpan > 0.0 ? Math.max(0.0, Math.min(1.0, (rng.getHigh() - rng.getMin()) / rngSpan)) : 0.0;
                        int minX = (int) Math.round(barW * pctLow);
                        int maxX = (int) Math.round(barW * pctHigh);

                        if (maxX > minX) {
                            Render2D.drawPill(extractor, barX + minX, barY, maxX - minX, 4, applyAlpha(MOD_GRAD_TOP, aK));
                        }
                        Render2D.drawRoundedRect(extractor, barX + minX - 4, barY - 3, 8, 10, 4.0f, applyAlpha(0xFFFFFFFF, aK));
                        Render2D.drawRoundedRect(extractor, barX + maxX - 4, barY - 3, 8, 10, 4.0f, applyAlpha(0xFFFFFFFF, aK));

                        setY += 30;

                    } else if (sSetting instanceof ModeSetting mode) {
                        boolean hov = p >= 0.6f && mouseX >= rightX + 12 && mouseX <= rightX + fullW - 12 && mouseY >= setY && mouseY <= setY + 22;
                        if (hov) {
                            Render2D.drawRoundedRect(extractor, intX + 12 + offXK, setY, fullW - 24, 22, 6.0f, applyAlpha(CARD_HOVER, aK));
                        }

                        extractor.text(this.font, styled(mode.getName()), (int) (intX + 18 + offXK), setY + 7, applyAlpha(TEXT_MUTED, aK), false);
                        String mVal = mode.getValue() != null ? mode.getValue() : "";
                        int mW = styledWidth(mVal);
                        extractor.text(this.font, styledBold(mVal), (int) (intX + fullW - 20 - mW + offXK), setY + 7, applyAlpha(MOD_GRAD_TOP, aK), false);
                        setY += 26;

                    } else if (sSetting instanceof StringSetting str) {
                        boolean isEditing = (editingStringSetting == str);
                        boolean hov = p >= 0.6f && mouseX >= rightX + 12 && mouseX <= rightX + fullW - 12 && mouseY >= setY && mouseY <= setY + 22;
                        if (hov || isEditing) {
                            Render2D.drawRoundedRect(extractor, intX + 12 + offXK, setY, fullW - 24, 22, 6.0f, applyAlpha(isEditing ? ACCENT_PILL : CARD_HOVER, aK));
                        }

                        String val = str.getValue() != null ? str.getValue() : "";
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

                            Render2D.drawRoundedRectWithBorder(extractor, pickerX, pickerY, pickerW, pickerH, 7.0f, 0x99111318, 0x22FFFFFF, 1.0f, aK);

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

                            Render2D.drawRoundedRect(extractor, svX, svY, svW, svH, 5.0f, applyAlpha(hueColor, aK));
                            Render2D.drawRoundedGradientRect(extractor, svX, svY, svW, svH, 5.0f, 0xFFFFFFFF, 0x00FFFFFF, 0, 0, 0.0f, false, aK);
                            Render2D.drawRoundedGradientRect(extractor, svX, svY, svW, svH, 5.0f, 0x00000000, 0xFF000000, 0x33FFFFFF, 0x33FFFFFF, 1.0f, true, aK);

                            float curX = svX + sat * svW;
                            float curY = svY + (1.0f - bri) * svH;
                            Render2D.drawCircleSdf(extractor, curX, curY, 4.5f, applyAlpha(0xFF000000, aK));
                            Render2D.drawCircleSdf(extractor, curX, curY, 3.2f, applyAlpha(0xFFFFFFFF, aK));

                            int barX = pickerX + 8;
                            int barW = pickerW - 16;
                            int hueBarY = pickerY + 66;
                            Render2D.drawHueBar(extractor, barX, hueBarY, barW, 6.0f, 3.0f, aK);
                            int hueKnobX = barX + (int) Math.round(barW * hue);
                            Render2D.drawRoundedRect(extractor, hueKnobX - 2, hueBarY - 2, 5, 10, 2.5f, applyAlpha(0xFFFFFFFF, aK));

                            int alphaBarY = pickerY + 78;
                            int pureRgb = col.getRGB() & 0x00FFFFFF;
                            Render2D.drawTintedGradientRect(extractor, barX, alphaBarY, barW, 6.0f, 3.0f, 0x22FFFFFF, 0xFFFFFFFF, 0, 0, 0.0f, false, applyAlpha(0xFF000000 | pureRgb, aK));
                            Render2D.drawRoundedRectWithBorder(extractor, barX, alphaBarY, barW, 6.0f, 3.0f, 0x00000000, 0x22FFFFFF, 0.75f, aK);
                            int alphaKnobX = barX + (int) Math.round(barW * (alphaVal / 255.0f));
                            Render2D.drawRoundedRect(extractor, alphaKnobX - 2, alphaBarY - 2, 5, 10, 2.5f, applyAlpha(0xFFFFFFFF, aK));

                            int footerY = pickerY + 91;
                            Render2D.drawCircleSdf(extractor, barX + 5.0f, footerY + 4.0f, 4.0f, applyAlpha(col.getRGB(), aK));
                            String hexStr = col.getHex();
                            extractor.text(this.font, styledBold(hexStr), barX + 14, footerY, applyAlpha(TEXT_MUTED, aK), false);
                            String alphaStr = col.getAlphaPercentString();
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
                        String kName = isBinding ? "..." : ks.getBracketKeyName();
                        int kw = styledWidth(kName);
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

    private List<Module> getFilteredModules() {
        FallbackCguiClient client = FallbackCguiClient.getInstance();
        if (client == null) return List.of();
        List<Module> all = client.getModuleManager().getModules();
        int count = all.size();
        if (cachedFilterCat == selectedCategory && searchFilter.equals(cachedFilterStr) && count == cachedModuleCount) {
            return filteredCache;
        }
        cachedFilterCat = selectedCategory;
        cachedFilterStr = searchFilter;
        cachedModuleCount = count;
        filteredCache.clear();

        String filter = searchFilter.toLowerCase().trim();

        for (int i = 0; i < count; i++) {
            Module m = all.get(i);
            if (!filter.isEmpty()) {
                if (m.getName().toLowerCase().contains(filter) || m.getDescription().toLowerCase().contains(filter)) {
                    filteredCache.add(m);
                }
            } else {
                if (m.getCategory() == selectedCategory) {
                    filteredCache.add(m);
                }
            }
        }
        return filteredCache;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        float uiScale = getUiScale();
        int vw = virtualWidth(uiScale);
        double mx = event.x() / uiScale;
        double my = event.y() / uiScale;
        int button = event.button();

        int totalH = 300;
        int leftW = 140;
        int centerW = 270;
        int rightW = 230;

        int iw = (int) Math.round(islandWidth);
        int ix = (vw - iw) / 2;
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

        if (!leftPaneHidden && leftPaneProgress >= 0.6 && mx >= leftX && mx <= leftX + leftW && my >= leftY && my <= leftY + totalH) {
            lastHeaderClickTime = 0L;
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
            if (mx >= centerX && mx <= centerX + centerW + rightW + 14 && my >= centerY && my <= centerY + totalH) {
                if (my >= listTop && my <= listBottom) {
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
                            return true;
                        }
                    }
                }
                return true;
            }
        }

        if (mx >= centerX && mx <= centerX + centerW && my >= centerY && my <= centerY + totalH) {
            int listTop = (int) centerY + 36;
            if (button == 0 && my < listTop) {
                long nowMs = System.currentTimeMillis();
                if (lastHeaderClickTime > 0L && (nowMs - lastHeaderClickTime) < 350L) {
                    leftPaneHidden = !leftPaneHidden;
                    lastHeaderClickTime = 0L;
                } else {
                    lastHeaderClickTime = nowMs;
                }
                return true;
            }
            lastHeaderClickTime = 0L;
            int listBottom = (int) centerY + totalH - 12;
            int curY = listTop + 4 + (int) Math.round(centerScroll);
            for (Module m : getFilteredModules()) {
                if (my >= listTop && my <= listBottom && mx >= centerX + 10 && mx <= centerX + centerW - 10 && my >= curY && my <= curY + 28) {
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

        lastHeaderClickTime = 0L;
        KeySetting prevKey = bindingKeySetting;
        StringSetting prevStr = editingStringSetting;
        bindingModule = null;
        bindingKeySetting = null;
        editingStringSetting = null;

        int rightListTop = (int) rightY + 12;
        int rightListBottom = (int) rightY + totalH - 12;
        if (button == 0 && drawerModule != null && drawerProgress >= 0.6 && mx >= rightX && mx <= rightX + rightW && my >= rightListTop && my <= rightListBottom) {
            int setY = (int) rightY + 16 + (int) Math.round(rightScroll);

            if (mx >= rightX + 12 && mx <= rightX + rightW - 12 && my >= setY && my <= setY + 20) {
                bindingModule = drawerModule;
                return true;
            }
            setY += 26;

            for (Setting<?> s : drawerModule.getSettings()) {
                if (!s.isVisible()) continue;

                if (s instanceof BooleanSetting bool) {
                    if (mx >= rightX + 12 && mx <= rightX + rightW - 12 && my >= setY && my <= setY + 22) {
                        bool.setValue(!Boolean.TRUE.equals(bool.getValue()));
                        clampRightScroll(totalH);
                        return true;
                    }
                    setY += 26;

                } else if (s instanceof NumberSetting num) {
                    int barX = (int) rightX + 18;
                    int barY = setY + 16;
                    int barW = rightW - 36;
                    if (mx >= barX && mx <= barX + barW && my >= barY - 6 && my <= barY + 10) {
                        draggingNumberSetting = num;
                        dragBarX = barX;
                        dragBarW = barW;
                        setDragging(true);
                        updateNumberDrag(mx);
                        return true;
                    }
                    setY += 30;

                } else if (s instanceof RangeSetting rng) {
                    int barX = (int) rightX + 18;
                    int barY = setY + 16;
                    int barW = rightW - 36;
                    if (mx >= barX && mx <= barX + barW && my >= barY - 6 && my <= barY + 10) {
                        double rngSpan = rng.getMax() - rng.getMin();
                        double pctLow = rngSpan > 0.0 ? Math.max(0.0, Math.min(1.0, (rng.getLow() - rng.getMin()) / rngSpan)) : 0.0;
                        double pctHigh = rngSpan > 0.0 ? Math.max(0.0, Math.min(1.0, (rng.getHigh() - rng.getMin()) / rngSpan)) : 0.0;
                        int minX = barX + (int) Math.round(barW * pctLow);
                        int maxX = barX + (int) Math.round(barW * pctHigh);

                        draggingRangeSetting = rng;
                        dragBarX = barX;
                        dragBarW = barW;
                        setDragging(true);
                        if (minX == maxX) {
                            draggingRangeHigh = (mx >= minX);
                        } else {
                            draggingRangeHigh = Math.abs(mx - maxX) < Math.abs(mx - minX);
                        }

                        updateRangeDrag(mx);
                        return true;
                    }
                    setY += 30;

                } else if (s instanceof ModeSetting mode) {
                    if (mx >= rightX + 12 && mx <= rightX + rightW - 12 && my >= setY && my <= setY + 22) {
                        mode.cycle();
                        clampRightScroll(totalH);
                        return true;
                    }
                    setY += 26;

                } else if (s instanceof StringSetting str) {
                    if (mx >= rightX + 12 && mx <= rightX + rightW - 12 && my >= setY && my <= setY + 22) {
                        editingStringSetting = (prevStr == str) ? null : str;
                        return true;
                    }
                    setY += 26;

                } else if (s instanceof ColorSetting col) {
                    if (mx >= rightX + 12 && mx <= rightX + rightW - 12 && my >= setY && my <= setY + 22) {
                        col.toggleExpanded();
                        clampRightScroll(totalH);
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
                                dragSvX = svX;
                                dragSvY = svY;
                                dragSvW = svW;
                                dragSvH = svH;
                                setDragging(true);
                                updateColorDrag(mx, my);
                                return true;
                            }

                            int barX = pickerX + 8;
                            int barW = pickerW - 16;
                            int hueBarY = pickerY + 66;
                            if (my >= hueBarY - 4 && my <= hueBarY + 10 && mx >= barX && mx <= barX + barW) {
                                draggingColorSetting = col;
                                draggingColorBar = 1;
                                dragBarX = barX;
                                dragBarW = barW;
                                setDragging(true);
                                updateColorDrag(mx, my);
                                return true;
                            }

                            int alphaBarY = pickerY + 78;
                            if (my >= alphaBarY - 4 && my <= alphaBarY + 10 && mx >= barX && mx <= barX + barW) {
                                draggingColorSetting = col;
                                draggingColorBar = 2;
                                dragBarX = barX;
                                dragBarW = barW;
                                setDragging(true);
                                updateColorDrag(mx, my);
                                return true;
                            }

                            return true;
                        }
                        setY += pickerH + 8;
                    }

                } else if (s instanceof ButtonSetting btn) {
                    if (mx >= rightX + 12 && mx <= rightX + rightW - 12 && my >= setY && my <= setY + 22) {
                        btn.click();
                        return true;
                    }
                    setY += 26;

                } else if (s instanceof KeySetting ks) {
                    if (mx >= rightX + 12 && mx <= rightX + rightW - 12 && my >= setY && my <= setY + 22) {
                        bindingKeySetting = (prevKey == ks) ? null : ks;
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
                        clampRightScroll(totalH);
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

    private void updateNumberDrag(double mx) {
        if (draggingNumberSetting == null || dragBarW <= 0) return;
        double dragPct = Math.max(0.0, Math.min(1.0, (mx - dragBarX) / (double) dragBarW));
        double val = draggingNumberSetting.getMin() + dragPct * (draggingNumberSetting.getMax() - draggingNumberSetting.getMin());
        draggingNumberSetting.setValue(Math.round(val * 100.0) / 100.0);
    }

    private void updateRangeDrag(double mx) {
        if (draggingRangeSetting == null || dragBarW <= 0) return;
        double dragPct = Math.max(0.0, Math.min(1.0, (mx - dragBarX) / (double) dragBarW));
        double val = draggingRangeSetting.getMin() + dragPct * (draggingRangeSetting.getMax() - draggingRangeSetting.getMin());
        val = Math.round(val * 100.0) / 100.0;
        if (draggingRangeHigh) {
            if (val < draggingRangeSetting.getLow()) {
                draggingRangeSetting.setLow(val);
            }
            draggingRangeSetting.setHigh(val);
        } else {
            if (val > draggingRangeSetting.getHigh()) {
                draggingRangeSetting.setHigh(val);
            }
            draggingRangeSetting.setLow(val);
        }
    }

    private void updateColorDrag(double mx, double my) {
        if (draggingColorSetting == null) return;
        float[] hsb = draggingColorSetting.getHSB();
        if (draggingColorBar == 3 && dragSvW > 0 && dragSvH > 0) {
            float newSat = (float) Math.max(0.0, Math.min(1.0, (mx - dragSvX) / (double) dragSvW));
            float newBri = (float) Math.max(0.0, Math.min(1.0, 1.0 - (my - dragSvY) / (double) dragSvH));
            draggingColorSetting.setFromHSB(hsb[0], newSat, newBri);
        } else if (draggingColorBar == 1 && dragBarW > 0) {
            float newHue = (float) Math.max(0.0, Math.min(1.0, (mx - dragBarX) / (double) dragBarW));
            draggingColorSetting.setFromHSB(newHue, hsb[1], hsb[2]);
        } else if (draggingColorBar == 2 && dragBarW > 0) {
            int newAlpha = (int) Math.round(255.0 * Math.max(0.0, Math.min(1.0, (mx - dragBarX) / (double) dragBarW)));
            draggingColorSetting.setValue(new java.awt.Color(
                draggingColorSetting.getRed(),
                draggingColorSetting.getGreen(),
                draggingColorSetting.getBlue(),
                newAlpha
            ));
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (draggingNumberSetting != null || draggingRangeSetting != null || draggingColorSetting != null) {
            float uiScale = getUiScale();
            double mx = event.x() / uiScale;
            double my = event.y() / uiScale;
            if (draggingNumberSetting != null) {
                updateNumberDrag(mx);
                return true;
            }
            if (draggingRangeSetting != null) {
                updateRangeDrag(mx);
                return true;
            }
            if (draggingColorSetting != null) {
                updateColorDrag(mx, my);
                return true;
            }
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        setDragging(false);
        draggingNumberSetting = null;
        draggingRangeSetting = null;
        draggingColorSetting = null;
        draggingColorBar = 0;
        return super.mouseReleased(event);
    }

    private void clampRightScroll(int totalH) {
        if (drawerModule == null) {
            targetRightScroll = 0;
            return;
        }
        int contentH = 26 + (hasConfigurableSettings(drawerModule) ? 36 : 0);
        for (Setting<?> s : drawerModule.getSettings()) {
            if (!s.isVisible()) continue;
            if (s instanceof ColorSetting cs && cs.isExpanded()) {
                contentH += 138;
            } else if (s instanceof NumberSetting || s instanceof RangeSetting) {
                contentH += 30;
            } else {
                contentH += 26;
            }
        }
        int visibleH = totalH - 46;
        if (contentH > visibleH) {
            double maxScroll = -(contentH - visibleH + 12);
            if (targetRightScroll > 0) targetRightScroll = 0;
            if (targetRightScroll < maxScroll) targetRightScroll = maxScroll;
        } else {
            targetRightScroll = 0;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        float uiScale = getUiScale();
        double mx = mouseX / uiScale;
        double my = mouseY / uiScale;
        int totalH = 300;
        int centerW = 270;
        int rightW = 230;

        if (showingThemes) {
            if (mx >= centerX && mx <= centerX + centerW + rightW + 14 && my >= centerY && my <= centerY + totalH) {
                targetThemeScroll += verticalAmount * 28;
                int cols = 3;
                int cardH = 72;
                int gapY = 14;
                int totalRows = (ThemeManager.INSTANCE.getThemes().size() + cols - 1) / cols;
                int totalContentH = totalRows * (cardH + gapY) + 20;
                int viewH = (totalH - 16) - 56;
                double minScroll = Math.min(0, viewH - totalContentH);
                if (targetThemeScroll < minScroll) targetThemeScroll = minScroll;
                if (targetThemeScroll > 0) targetThemeScroll = 0;
                return true;
            }
            return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }

        float pClamped = Math.max(0.0f, Math.min(1.0f, (float) drawerProgress));
        int currentRightX = (int) Math.round(rightX - FADE_SLIDE * (1.0f - pClamped));

        if (mx >= centerX && mx <= centerX + centerW && my >= centerY && my <= centerY + totalH) {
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

        if (drawerModule != null && drawerProgress > 0.5 && mx >= currentRightX && mx <= currentRightX + rightW && my >= rightY && my <= rightY + totalH) {
            targetRightScroll += verticalAmount * 28;
            clampRightScroll(totalH);
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        String added = event.codepointAsString();
        if (added.isEmpty()) return super.charTyped(event);

        if (searchFocused) {
            if (searchFilter.length() < 64) {
                searchFilter += added;
                targetCenterScroll = 0;
                centerScroll = 0;
            }
            return true;
        }

        if (editingStringSetting != null) {
            String cur = editingStringSetting.getValue() != null ? editingStringSetting.getValue() : "";
            if (cur.length() < 64) {
                editingStringSetting.setValue(cur + added);
            }
            return true;
        }

        return super.charTyped(event);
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
            }
            return true;
        }

        if (editingStringSetting != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) {
                editingStringSetting = null;
                return true;
            } else if (key == GLFW.GLFW_KEY_BACKSPACE) {
                String cur = editingStringSetting.getValue() != null ? editingStringSetting.getValue() : "";
                if (!cur.isEmpty()) {
                    editingStringSetting.setValue(cur.substring(0, cur.length() - 1));
                }
                return true;
            }
            return true;
        }

        if (bindingKeySetting != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_BACKSPACE) {
                bindingKeySetting.setKey(GLFW.GLFW_KEY_UNKNOWN);
            } else if (key > 0) {
                bindingKeySetting.setKey(key);
            } else {
                return true;
            }
            bindingKeySetting = null;
            return true;
        }

        if (bindingModule != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_BACKSPACE) {
                if (!"ClickGUI".equalsIgnoreCase(bindingModule.getName())) {
                    bindingModule.setKey(GLFW.GLFW_KEY_UNKNOWN);
                }
            } else if (key > 0) {
                bindingModule.setKey(key);
            } else {
                return true;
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
}

