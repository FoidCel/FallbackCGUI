package fallbackcgui.client.ui.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import fallbackcgui.client.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class Render2D {

    private static final int WHITE = 0xFFFFFFFF;
    private static final long MAX_CACHE_BYTES = 128L * 1024L * 1024L;
    private static final int MAX_CACHE_ENTRIES = 160;
    private static final long STALE_NS = 2_000_000_000L;
    private static final HashMap<Key, Baked> CACHE = new HashMap<>();
    private static long cacheBytes = 0L;
    private static int textureCounter = 0;

    private static final int GREY_START = 0xFFFFFFFF;
    private static final int GREY_END = 0xFF9AA4B2;

    private static final int PILL_FILL_A = (0x42 << 24) | (GREY_START & 0x00FFFFFF);
    private static final int PILL_FILL_B = (0x29 << 24) | (GREY_END & 0x00FFFFFF);
    private static final int PILL_BORDER_A = (0x8C << 24) | (GREY_START & 0x00FFFFFF);
    private static final int PILL_BORDER_B = (0x4D << 24) | (GREY_END & 0x00FFFFFF);
    private static final int BAR_TOP = GREY_START;
    private static final int BAR_BOT = GREY_END;
    private static final int PILL_HIGHLIGHT = 0x1AFFFFFF;
    private static final float PILL_BORDER_PHYS = 1.5f;

    private record Key(int w, int h, int r100, int t100, int fa, int fb, int ba, int bb, boolean vertical) {}

    private static final class Baked extends DynamicTexture {
        final Identifier id;
        final int width;
        final int height;
        long lastUsed;

        Baked(Identifier id, NativeImage image) {
            super(() -> "fallback_sdf", image);
            this.id = id;
            this.width = image.getWidth();
            this.height = image.getHeight();
            this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }
    }

    private static float guiScale() {
        Minecraft mc = Minecraft.getInstance();
        float s = (mc != null && mc.getWindow() != null) ? (float) mc.getWindow().getGuiScale() : 2.0f;
        return s <= 0.0f ? 1.0f : s;
    }

    private static int alphaOf(int c) {
        return (c >>> 24) & 0xFF;
    }

    private static float clamp01(float v) {
        return v < 0.0f ? 0.0f : (v > 1.0f ? 1.0f : v);
    }

    private static int lerpChannel(int a, int b, float u) {
        return Math.round(a + (b - a) * u);
    }

    private static int lerpArgb(int c1, int c2, float u) {
        return (lerpChannel(c1 >>> 24, c2 >>> 24, u) << 24)
            | (lerpChannel((c1 >> 16) & 0xFF, (c2 >> 16) & 0xFF, u) << 16)
            | (lerpChannel((c1 >> 8) & 0xFF, (c2 >> 8) & 0xFF, u) << 8)
            | lerpChannel(c1 & 0xFF, c2 & 0xFF, u);
    }

    private static int scaleAlpha(int c, int maxA) {
        int a = Math.round(alphaOf(c) * 255.0f / maxA);
        return (Math.min(255, a) << 24) | (c & 0x00FFFFFF);
    }

    private static NativeImage bakeImage(int w, int h, float r, float t, int fa, int fb, int ba, int bb, boolean vertical) {
        NativeImage image = new NativeImage(w, h, false);
        float hw = w * 0.5f;
        float hh = h * 0.5f;
        float rr = Math.min(r, Math.min(hw, hh));
        float ex = hw - rr;
        float ey = hh - rr;
        boolean hasBorder = t > 0.0f && (alphaOf(ba) > 0 || alphaOf(bb) > 0);
        int n = vertical ? h : w;
        int[] colF = new int[n];
        int[] colB = new int[n];
        for (int i = 0; i < n; i++) {
            float u = (i + 0.5f) / n;
            colF[i] = lerpArgb(fa, fb, u);
            colB[i] = lerpArgb(ba, bb, u);
        }
        for (int y = 0; y < h; y++) {
            float qy = Math.abs(y + 0.5f - hh) - ey;
            for (int x = 0; x < w; x++) {
                float qx = Math.abs(x + 0.5f - hw) - ex;
                float d = (qx > 0.0f && qy > 0.0f)
                    ? (float) Math.sqrt(qx * qx + qy * qy) - rr
                    : Math.max(qx, qy) - rr;
                float outer = clamp01(0.5f - d);
                int idx = vertical ? y : x;
                int f = colF[idx];
                int b = colB[idx];
                int px;
                if (hasBorder ? d <= -t - 0.5f : d <= -0.5f) {
                    px = f;
                } else if (outer <= 0.0f) {
                    px = (hasBorder ? b : f) & 0x00FFFFFF;
                } else if (!hasBorder) {
                    px = (Math.round(alphaOf(f) * outer) << 24) | (f & 0x00FFFFFF);
                } else {
                    float inner = clamp01(0.5f - (d + t));
                    float bc = Math.max(0.0f, outer - inner);
                    float aF = alphaOf(f) * (1.0f / 255.0f) * inner;
                    float aB = alphaOf(b) * (1.0f / 255.0f) * bc;
                    float aO = aF + aB * (1.0f - aF);
                    if (aO <= 0.0f) {
                        px = b & 0x00FFFFFF;
                    } else {
                        float wF = aF / aO;
                        float wB = 1.0f - wF;
                        int rc = Math.round(((f >> 16) & 0xFF) * wF + ((b >> 16) & 0xFF) * wB);
                        int gc = Math.round(((f >> 8) & 0xFF) * wF + ((b >> 8) & 0xFF) * wB);
                        int bl = Math.round((f & 0xFF) * wF + (b & 0xFF) * wB);
                        px = (Math.round(aO * 255.0f) << 24) | (rc << 16) | (gc << 8) | bl;
                    }
                }
                image.setPixel(x, y, px);
            }
        }
        return image;
    }

    private static void evictStale(long now) {
        if (cacheBytes < MAX_CACHE_BYTES && CACHE.size() < MAX_CACHE_ENTRIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        TextureManager tm = mc.getTextureManager();
        if (tm == null) return;
        Iterator<Map.Entry<Key, Baked>> it = CACHE.entrySet().iterator();
        while (it.hasNext()) {
            Baked b = it.next().getValue();
            if (now - b.lastUsed > STALE_NS) {
                tm.release(b.id);
                cacheBytes -= (long) b.width * b.height * 4L;
                it.remove();
            }
        }
        while ((CACHE.size() >= MAX_CACHE_ENTRIES || cacheBytes >= MAX_CACHE_BYTES) && !CACHE.isEmpty()) {
            Map.Entry<Key, Baked> oldest = null;
            for (Map.Entry<Key, Baked> e : CACHE.entrySet()) {
                if (oldest == null || e.getValue().lastUsed < oldest.getValue().lastUsed) {
                    oldest = e;
                }
            }
            if (oldest == null) break;
            Baked b = oldest.getValue();
            tm.release(b.id);
            cacheBytes -= (long) b.width * b.height * 4L;
            CACHE.remove(oldest.getKey());
        }
    }

    public static void clearBakedCache() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        TextureManager tm = mc.getTextureManager();
        if (tm == null) return;
        for (Baked b : CACHE.values()) {
            tm.release(b.id);
        }
        CACHE.clear();
        cacheBytes = 0L;
    }

    private static Baked obtain(int w, int h, float rPhys, float tPhys, int fa, int fb, int ba, int bb, boolean vertical) {
        Key key = new Key(w, h, Math.round(rPhys * 100.0f), Math.round(tPhys * 100.0f), fa, fb, ba, bb, vertical);
        long now = System.nanoTime();
        Baked baked = CACHE.get(key);
        if (baked == null) {
            evictStale(now);
            NativeImage image = bakeImage(w, h, rPhys, tPhys, fa, fb, ba, bb, vertical);
            Identifier id = Identifier.fromNamespaceAndPath("fallbackcgui", "sdf/s" + (textureCounter++));
            baked = new Baked(id, image);
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.getTextureManager() != null) {
                mc.getTextureManager().register(id, baked);
            }
            CACHE.put(key, baked);
            cacheBytes += (long) w * h * 4L;
        }
        baked.lastUsed = now;
        return baked;
    }

    private static void blitBaked(GuiGraphicsExtractor extractor, Baked baked, float x, float y, float w, float h, int tint) {
        Matrix3x2fStack pose = extractor.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(w / baked.width, h / baked.height);
        extractor.blit(RenderPipelines.GUI_TEXTURED, baked.id, 0, 0, 0.0f, 0.0f, baked.width, baked.height, baked.width, baked.height, tint);
        pose.popMatrix();
    }

    private static void drawShape(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, int fa, int fb, int ba, int bb, float tPhys, boolean vertical, int tint) {
        if (w <= 0.0f || h <= 0.0f) return;
        float gs = guiScale();
        int tw = Math.max(1, (int) Math.round(w * gs));
        int th = Math.max(1, (int) Math.round(h * gs));
        float rPhys = Math.min((float) Math.round(r * gs), Math.min(tw, th) * 0.5f);
        Baked baked = obtain(tw, th, rPhys, tPhys, fa, fb, ba, bb, vertical);
        blitBaked(extractor, baked, x, y, w, h, tint);
    }

    private static void drawNormalized(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, int fa, int fb, int ba, int bb, float tPhys, boolean vertical, float alphaMul) {
        boolean hasBorder = tPhys > 0.0f && (alphaOf(ba) > 0 || alphaOf(bb) > 0);
        int bA = hasBorder ? ba : 0;
        int bB = hasBorder ? bb : 0;
        int maxA = Math.max(Math.max(alphaOf(fa), alphaOf(fb)), Math.max(alphaOf(bA), alphaOf(bB)));
        if (maxA <= 0) return;
        int tintA = Math.round(maxA * alphaMul);
        if (tintA <= 0) return;
        drawShape(extractor, x, y, w, h, r, scaleAlpha(fa, maxA), scaleAlpha(fb, maxA), scaleAlpha(bA, maxA), scaleAlpha(bB, maxA), hasBorder ? tPhys : 0.0f, vertical, (Math.min(255, tintA) << 24) | 0x00FFFFFF);
    }

    public static void drawRect(GuiGraphicsExtractor extractor, int x, int y, int width, int height, int color) {
        extractor.fill(x, y, x + width, y + height, color);
    }

    public static void drawBorderedRect(GuiGraphicsExtractor extractor, int x, int y, int width, int height, int borderWidth, int fillColor, int borderColor) {
        drawRect(extractor, x, y, width, height, fillColor);
        drawRect(extractor, x, y, width, borderWidth, borderColor);
        drawRect(extractor, x, y + height - borderWidth, width, borderWidth, borderColor);
        drawRect(extractor, x, y + borderWidth, borderWidth, height - borderWidth * 2, borderColor);
        drawRect(extractor, x + width - borderWidth, y + borderWidth, borderWidth, height - borderWidth * 2, borderColor);
    }

    public static void drawGradientRect(GuiGraphicsExtractor extractor, int x, int y, int w, int h, int topColor, int bottomColor) {
        extractor.fillGradient(x, y, x + w, y + h, topColor, bottomColor);
    }

    public static void drawRoundedRect(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, int color) {
        if (alphaOf(color) == 0) return;
        drawShape(extractor, x, y, w, h, r, WHITE, WHITE, 0, 0, 0.0f, false, color);
    }

    public static void drawRoundedRectWithBorder(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, int fillColor, int borderColor, float borderThickness) {
        if (borderThickness <= 0.0f || alphaOf(borderColor) == 0) {
            drawRoundedRect(extractor, x, y, w, h, r, fillColor);
            return;
        }
        drawNormalized(extractor, x, y, w, h, r, fillColor, fillColor, borderColor, borderColor, borderThickness * guiScale(), false, 1.0f);
    }

    public static void drawRoundedGradientRect(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, int fillA, int fillB, int borderA, int borderB, float borderThicknessPhys, boolean vertical) {
        drawNormalized(extractor, x, y, w, h, r, fillA, fillB, borderA, borderB, borderThicknessPhys, vertical, 1.0f);
    }

    public static void drawRoundedGradientRect(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, int fillA, int fillB, int borderA, int borderB, float borderThicknessPhys, boolean vertical, float alphaMul) {
        drawNormalized(extractor, x, y, w, h, r, fillA, fillB, borderA, borderB, borderThicknessPhys, vertical, alphaMul);
    }

    public static void drawRoundedGradient(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, int topColor, int bottomColor) {
        drawRoundedGradientRect(extractor, x, y, w, h, r, topColor, bottomColor, 0, 0, 0.0f, true);
    }

    public static void drawRoundedGradientBorder(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, int topColor, int bottomColor, int borderColor, float borderThickness) {
        drawRoundedGradientRect(extractor, x, y, w, h, r, topColor, bottomColor, borderColor, borderColor, borderThickness * guiScale(), true);
    }

    public static void drawCircleSdf(GuiGraphicsExtractor extractor, float centerX, float centerY, float radius, int color) {
        if (radius <= 0.0f || alphaOf(color) == 0) return;
        float gs = guiScale();
        int diam = (int) Math.ceil(radius * 2.0f * gs);
        int d = Math.max(8, ((diam + 3) / 4) * 4);
        Baked baked = obtain(d, d, d * 0.5f - 1.0f, 0.0f, WHITE, WHITE, 0, 0, false);
        float quad = radius * 2.0f * d / (d - 2.0f);
        blitBaked(extractor, baked, centerX - quad * 0.5f, centerY - quad * 0.5f, quad, quad, color);
    }

    public static void drawSelectionPill(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, float alpha) {
        drawSelectionPill(extractor, x, y, w, h, r, alpha, true);
    }

    public static void drawSelectionPill(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, float alpha, boolean withBar) {
        if (alpha <= 0.01f) return;
        float a = Math.min(alpha, 1.0f);

        int accent = ThemeManager.INSTANCE.getAccent();
        int secondary = ThemeManager.INSTANCE.getSecondary();
        int fillA = (0x42 << 24) | (accent & 0x00FFFFFF);
        int fillB = (0x29 << 24) | (secondary & 0x00FFFFFF);
        int borderA = (0x8C << 24) | (accent & 0x00FFFFFF);
        int borderB = (0x4D << 24) | (secondary & 0x00FFFFFF);

        drawNormalized(extractor, x, y, w, h, r, fillA, fillB, borderA, borderB, PILL_BORDER_PHYS, false, a);

        float gs = guiScale();
        float physW = w * gs;
        float physR = Math.min(r * gs, physW / 2.0f);
        int highlightCol = applyAlpha(PILL_HIGHLIGHT, a);
        int hX1 = (int) Math.ceil(physR);
        int hX2 = (int) Math.floor(physW - physR);
        if (hX1 < hX2 && alphaOf(highlightCol) > 0) {
            Matrix3x2fStack pose = extractor.pose();
            pose.pushMatrix();
            pose.translate(x, y);
            pose.scale(1.0f / gs, 1.0f / gs);
            int row = (int) Math.ceil(PILL_BORDER_PHYS);
            extractor.fill(hX1, row, hX2, row + 1, highlightCol);
            pose.popMatrix();
        }

        if (withBar) {
            float barH = h * 0.55f;
            drawNormalized(extractor, x + 4.0f, y + (h - barH) / 2.0f, 3.0f, barH, 1.5f, accent, secondary, 0, 0, 0.0f, true, a);
        }
    }

    public static void drawPill(GuiGraphicsExtractor extractor, float x, float y, float w, float h, int color) {
        drawRoundedRect(extractor, x, y, w, h, h / 2.0f, color);
    }

    public static double animate(double target, double current, double speed) {
        return current + (target - current) * speed;
    }

    public static float easeOutCubic(float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        return (float) (1.0 - Math.pow(1.0 - t, 3));
    }

    public static float easeOutQuart(float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        return (float) (1.0 - Math.pow(1.0 - t, 4));
    }

    public static float easeOutBack(float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        float c1 = 1.70158f;
        float c3 = c1 + 1.0f;
        return 1.0f + c3 * (float) Math.pow(t - 1.0f, 3) + c1 * (float) Math.pow(t - 1.0f, 2);
    }

    public static int interpolateColor(int c1, int c2, float fraction) {
        fraction = Math.max(0.0f, Math.min(1.0f, fraction));
        int a1 = (c1 >> 24) & 0xFF;
        int r1 = (c1 >> 16) & 0xFF;
        int g1 = (c1 >> 8) & 0xFF;
        int b1 = c1 & 0xFF;

        int a2 = (c2 >> 24) & 0xFF;
        int r2 = (c2 >> 16) & 0xFF;
        int g2 = (c2 >> 8) & 0xFF;
        int b2 = c2 & 0xFF;

        int a = (int) (a1 + (a2 - a1) * fraction);
        int r = (int) (r1 + (r2 - r1) * fraction);
        int g = (int) (g1 + (g2 - g1) * fraction);
        int b = (int) (b1 + (b2 - b1) * fraction);

        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int applyAlpha(int color, float alphaFactor) {
        int a = (color >>> 24) & 0xFF;
        int newA = Math.max(0, Math.min(255, Math.round(a * alphaFactor)));
        return (newA << 24) | (color & 0x00FFFFFF);
    }

    public static float smoothstep(float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        return t * t * (3.0f - 2.0f * t);
    }

    public static void drawChevron(GuiGraphicsExtractor extractor, float cx, float cy, float s, float thickness, int color) {
        Minecraft mc = Minecraft.getInstance();
        float guiScale = (mc != null && mc.getWindow() != null) ? (float) mc.getWindow().getGuiScale() : 2.0f;
        if (guiScale <= 0.0f) guiScale = 1.0f;

        float pcx = cx * guiScale;
        float pcy = cy * guiScale;
        float ps = s * guiScale;
        float pth = thickness * guiScale;
        float halfTh = pth * 0.5f;

        float p1x = pcx - ps;
        float p1y = pcy - 1.4f * ps;
        float tipx = pcx + ps;
        float tipy = pcy;
        float p3x = pcx - ps;
        float p3y = pcy + 1.4f * ps;

        int minX = (int) Math.floor(pcx - ps - halfTh - 2.0f);
        int maxX = (int) Math.ceil(pcx + ps + halfTh + 2.0f);
        int minY = (int) Math.floor(pcy - 1.4f * ps - halfTh - 2.0f);
        int maxY = (int) Math.ceil(pcy + 1.4f * ps + halfTh + 2.0f);

        int baseA = (color >>> 24) & 0xFF;
        int baseRGB = color & 0x00FFFFFF;
        if (baseA <= 0) return;

        Matrix3x2fStack pose = extractor.pose();
        pose.pushMatrix();
        pose.scale(1.0f / guiScale, 1.0f / guiScale);

        float ba1x = tipx - p1x;
        float ba1y = tipy - p1y;
        float ba1LenSq = ba1x * ba1x + ba1y * ba1y;

        float ba2x = p3x - tipx;
        float ba2y = p3y - tipy;
        float ba2LenSq = ba2x * ba2x + ba2y * ba2y;

        for (int y = minY; y <= maxY; y++) {
            float py = y + 0.5f;
            int runStart = -1;
            int runEnd = -1;
            int runColor = 0;

            for (int x = minX; x <= maxX; x++) {
                float px = x + 0.5f;

                float pa1x = px - p1x;
                float pa1y = py - p1y;
                float h1 = (ba1LenSq > 0.0001f) ? Math.max(0.0f, Math.min(1.0f, (pa1x * ba1x + pa1y * ba1y) / ba1LenSq)) : 0.0f;
                float pr1x = pa1x - ba1x * h1;
                float pr1y = pa1y - ba1y * h1;
                float d1 = (float) Math.sqrt(pr1x * pr1x + pr1y * pr1y);

                float pa2x = px - tipx;
                float pa2y = py - tipy;
                float h2 = (ba2LenSq > 0.0001f) ? Math.max(0.0f, Math.min(1.0f, (pa2x * ba2x + pa2y * ba2y) / ba2LenSq)) : 0.0f;
                float pr2x = pa2x - ba2x * h2;
                float pr2y = pa2y - ba2y * h2;
                float d2 = (float) Math.sqrt(pr2x * pr2x + pr2y * pr2y);

                float d = Math.min(d1, d2) - halfTh;
                float cov = Math.max(0.0f, Math.min(1.0f, 0.5f - d));
                int alpha = (cov > 0.0f) ? Math.round(baseA * cov) : 0;
                int curColor = (alpha > 0) ? ((alpha << 24) | baseRGB) : 0;

                if (curColor == runColor && x == runEnd && curColor != 0) {
                    runEnd = x + 1;
                } else {
                    if (runColor != 0 && runStart != -1) {
                        extractor.fill(runStart, y, runEnd, y + 1, runColor);
                    }
                    runStart = (curColor != 0) ? x : -1;
                    runEnd = (curColor != 0) ? (x + 1) : -1;
                    runColor = curColor;
                }
            }

            if (runColor != 0 && runStart != -1) {
                extractor.fill(runStart, y, runEnd, y + 1, runColor);
            }
        }

        pose.popMatrix();
    }
}

