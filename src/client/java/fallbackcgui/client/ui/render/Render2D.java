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

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

public class Render2D {

    private static final int WHITE = 0xFFFFFFFF;
    private static final long MAX_CACHE_BYTES = 128L * 1024L * 1024L;
    private static final int MAX_CACHE_ENTRIES = 160;
    private static final LinkedHashMap<Key, Baked> CACHE = new LinkedHashMap<>(160, 0.75f, true);
    private static final ArrayList<Identifier> PENDING_RELEASE = new ArrayList<>();
    private static long cacheBytes = 0L;
    private static int textureCounter = 0;
    private static float frameGuiScale = 0.0f;

    private static final int PILL_HIGHLIGHT = 0x1AFFFFFF;
    private static final float PILL_BORDER_PHYS = 1.5f;

    private static final class Key {
        int w, h, r100, t100, fa, fb, ba, bb;
        boolean vertical;
        byte kind;
        int hash;

        Key() {}

        Key(Key src) {
            this.w = src.w;
            this.h = src.h;
            this.r100 = src.r100;
            this.t100 = src.t100;
            this.fa = src.fa;
            this.fb = src.fb;
            this.ba = src.ba;
            this.bb = src.bb;
            this.vertical = src.vertical;
            this.kind = src.kind;
            this.hash = src.hash;
        }

        void set(int w, int h, int r100, int t100, int fa, int fb, int ba, int bb, boolean vertical, byte kind) {
            this.w = w;
            this.h = h;
            this.r100 = r100;
            this.t100 = t100;
            this.fa = fa;
            this.fb = fb;
            this.ba = ba;
            this.bb = bb;
            this.vertical = vertical;
            this.kind = kind;
            int h0 = w;
            h0 = 31 * h0 + h;
            h0 = 31 * h0 + r100;
            h0 = 31 * h0 + t100;
            h0 = 31 * h0 + fa;
            h0 = 31 * h0 + fb;
            h0 = 31 * h0 + ba;
            h0 = 31 * h0 + bb;
            h0 = 31 * h0 + (vertical ? 1 : 0);
            h0 = 31 * h0 + kind;
            this.hash = h0;
        }

        @Override
        public int hashCode() {
            return hash;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof Key o)) return false;
            return w == o.w && h == o.h && r100 == o.r100 && t100 == o.t100
                && fa == o.fa && fb == o.fb && ba == o.ba && bb == o.bb
                && vertical == o.vertical && kind == o.kind;
        }
    }

    private static final Key LOOKUP = new Key();

    private static final class Baked extends DynamicTexture {
        final Identifier id;
        final int width;
        final int height;

        Baked(Identifier id, NativeImage image) {
            super(() -> "fallback_sdf", image);
            this.id = id;
            this.width = image.getWidth();
            this.height = image.getHeight();
            this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }
    }

    public static void beginFrame() {
        beginFrame(1.0f);
    }

    public static void beginFrame(float uiScale) {
        Minecraft mc = Minecraft.getInstance();
        float s = (mc != null && mc.getWindow() != null) ? (float) mc.getWindow().getGuiScale() : 2.0f;
        if (s <= 0.0f) s = 1.0f;
        float eff = s * (uiScale > 0.0f ? uiScale : 1.0f);
        frameGuiScale = eff <= 0.0f ? 1.0f : eff;
        if (!PENDING_RELEASE.isEmpty() && mc != null && mc.getTextureManager() != null) {
            TextureManager tm = mc.getTextureManager();
            for (int i = 0, n = PENDING_RELEASE.size(); i < n; i++) {
                tm.release(PENDING_RELEASE.get(i));
            }
            PENDING_RELEASE.clear();
        }
    }

    private static float guiScale() {
        if (frameGuiScale > 0.0f) return frameGuiScale;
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
        boolean solid = (fa == fb) && (ba == bb);
        int[] colF = null;
        int[] colB = null;
        if (!solid) {
            int n = vertical ? h : w;
            colF = new int[n];
            colB = new int[n];
            for (int i = 0; i < n; i++) {
                float u = (i + 0.5f) / n;
                colF[i] = lerpArgb(fa, fb, u);
                colB[i] = lerpArgb(ba, bb, u);
            }
        }
        for (int y = 0; y < h; y++) {
            float qy = Math.abs(y + 0.5f - hh) - ey;
            for (int x = 0; x < w; x++) {
                float qx = Math.abs(x + 0.5f - hw) - ex;
                float d = (qx > 0.0f && qy > 0.0f)
                    ? (float) Math.sqrt(qx * qx + qy * qy) - rr
                    : Math.max(qx, qy) - rr;
                float outer = clamp01(0.5f - d);
                int f = solid ? fa : colF[vertical ? y : x];
                int b = solid ? ba : colB[vertical ? y : x];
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

    private static void evictIfNeeded() {
        if (cacheBytes < MAX_CACHE_BYTES && CACHE.size() < MAX_CACHE_ENTRIES) return;
        Iterator<Map.Entry<Key, Baked>> it = CACHE.entrySet().iterator();
        while (it.hasNext() && (CACHE.size() >= MAX_CACHE_ENTRIES || cacheBytes >= MAX_CACHE_BYTES)) {
            Baked b = it.next().getValue();
            PENDING_RELEASE.add(b.id);
            cacheBytes -= (long) b.width * b.height * 4L;
            it.remove();
        }
    }

    private static Baked registerAndCache(int w, int h, NativeImage image) {
        Identifier id = Identifier.fromNamespaceAndPath("fallbackcgui", "sdf/s" + (textureCounter++));
        Baked baked = new Baked(id, image);
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getTextureManager() != null) {
            mc.getTextureManager().register(id, baked);
        }
        CACHE.put(new Key(LOOKUP), baked);
        cacheBytes += (long) w * h * 4L;
        return baked;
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
        for (int i = 0, n = PENDING_RELEASE.size(); i < n; i++) {
            tm.release(PENDING_RELEASE.get(i));
        }
        PENDING_RELEASE.clear();
        cacheBytes = 0L;
    }

    private static Baked obtain(int w, int h, float rPhys, float tPhys, int fa, int fb, int ba, int bb, boolean vertical) {
        LOOKUP.set(w, h, Math.round(rPhys * 100.0f), Math.round(tPhys * 100.0f), fa, fb, ba, bb, vertical, (byte) 0);
        Baked baked = CACHE.get(LOOKUP);
        if (baked == null) {
            evictIfNeeded();
            baked = registerAndCache(w, h, bakeImage(w, h, rPhys, tPhys, fa, fb, ba, bb, vertical));
        }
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
        if (width <= 0 || height <= 0) return;
        int bw = Math.max(0, Math.min(borderWidth, Math.min(width, height) / 2));
        drawRect(extractor, x, y, width, height, fillColor);
        if (bw == 0) return;
        drawRect(extractor, x, y, width, bw, borderColor);
        drawRect(extractor, x, y + height - bw, width, bw, borderColor);
        drawRect(extractor, x, y + bw, bw, height - bw * 2, borderColor);
        drawRect(extractor, x + width - bw, y + bw, bw, height - bw * 2, borderColor);
    }

    public static void drawGradientRect(GuiGraphicsExtractor extractor, int x, int y, int w, int h, int topColor, int bottomColor) {
        extractor.fillGradient(x, y, x + w, y + h, topColor, bottomColor);
    }

    public static void drawRoundedRect(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, int color) {
        if (alphaOf(color) == 0) return;
        drawShape(extractor, x, y, w, h, r, WHITE, WHITE, 0, 0, 0.0f, false, color);
    }

    public static void drawRoundedRectWithBorder(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, int fillColor, int borderColor, float borderThickness) {
        drawRoundedRectWithBorder(extractor, x, y, w, h, r, fillColor, borderColor, borderThickness, 1.0f);
    }

    public static void drawRoundedRectWithBorder(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, int fillColor, int borderColor, float borderThickness, float alphaMul) {
        if (borderThickness <= 0.0f || alphaOf(borderColor) == 0) {
            drawRoundedRect(extractor, x, y, w, h, r, alphaMul >= 0.999f ? fillColor : applyAlpha(fillColor, alphaMul));
            return;
        }
        drawNormalized(extractor, x, y, w, h, r, fillColor, fillColor, borderColor, borderColor, borderThickness * guiScale(), false, alphaMul);
    }

    public static void drawHueBar(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, float alphaMul) {
        if (w <= 0.0f || h <= 0.0f || alphaMul <= 0.01f) return;
        float gs = guiScale();
        int tw = Math.max(2, (int) Math.round(w * gs));
        int th = Math.max(1, (int) Math.round(h * gs));
        float rPhys = Math.min((float) Math.round(r * gs), Math.min(tw, th) * 0.5f);
        LOOKUP.set(tw, th, Math.round(rPhys * 100.0f), 0, WHITE, WHITE, 0, 0, false, (byte) 3);
        Baked baked = CACHE.get(LOOKUP);
        if (baked == null) {
            evictIfNeeded();
            NativeImage image = new NativeImage(tw, th, false);
            float hw = tw * 0.5f;
            float hh = th * 0.5f;
            float rr = Math.min(rPhys, Math.min(hw, hh));
            float ex = hw - rr;
            float ey = hh - rr;
            int[] cols = new int[tw];
            for (int px = 0; px < tw; px++) {
                float hue = (float) px / (float) Math.max(1, tw - 1);
                cols[px] = java.awt.Color.HSBtoRGB(hue, 1.0f, 1.0f);
            }
            for (int py = 0; py < th; py++) {
                float qy = Math.abs(py + 0.5f - hh) - ey;
                for (int px = 0; px < tw; px++) {
                    float qx = Math.abs(px + 0.5f - hw) - ex;
                    float d = (qx > 0.0f && qy > 0.0f)
                        ? (float) Math.sqrt(qx * qx + qy * qy) - rr
                        : Math.max(qx, qy) - rr;
                    float outer = clamp01(0.5f - d);
                    int a = Math.round(255.0f * outer);
                    image.setPixel(px, py, (a << 24) | (cols[px] & 0x00FFFFFF));
                }
            }
            Identifier id = Identifier.fromNamespaceAndPath("fallbackcgui", "sdf/s" + (textureCounter++));
            baked = new Baked(id, image);
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.getTextureManager() != null) {
                mc.getTextureManager().register(id, baked);
            }
            CACHE.put(new Key(LOOKUP), baked);
            cacheBytes += (long) tw * th * 4L;
        }
        int tintA = Math.max(0, Math.min(255, Math.round(255.0f * alphaMul)));
        blitBaked(extractor, baked, x, y, w, h, (tintA << 24) | 0x00FFFFFF);
    }

    public static void drawRoundedGradientRect(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, int fillA, int fillB, int borderA, int borderB, float borderThicknessPhys, boolean vertical) {
        drawNormalized(extractor, x, y, w, h, r, fillA, fillB, borderA, borderB, borderThicknessPhys, vertical, 1.0f);
    }

    public static void drawRoundedGradientRect(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, int fillA, int fillB, int borderA, int borderB, float borderThicknessPhys, boolean vertical, float alphaMul) {
        drawNormalized(extractor, x, y, w, h, r, fillA, fillB, borderA, borderB, borderThicknessPhys, vertical, alphaMul);
    }

    public static void drawTintedGradientRect(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, int fillA, int fillB, int borderA, int borderB, float borderThicknessPhys, boolean vertical, int tint) {
        if (w <= 0.0f || h <= 0.0f || alphaOf(tint) <= 0) return;
        boolean hasBorder = borderThicknessPhys > 0.0f && (alphaOf(borderA) > 0 || alphaOf(borderB) > 0);
        drawShape(extractor, x, y, w, h, r, fillA, fillB, hasBorder ? borderA : 0, hasBorder ? borderB : 0, hasBorder ? borderThicknessPhys : 0.0f, vertical, tint);
    }

    public static void drawRoundedGradient(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, int topColor, int bottomColor) {
        drawRoundedGradientRect(extractor, x, y, w, h, r, topColor, bottomColor, 0, 0, 0.0f, true);
    }

    public static void drawRoundedGradientBorder(GuiGraphicsExtractor extractor, float x, float y, float w, float h, float r, int topColor, int bottomColor, int borderColor, float borderThickness) {
        drawRoundedGradientRect(extractor, x, y, w, h, r, topColor, bottomColor, borderColor, borderColor, borderThickness * guiScale(), true);
    }

    private static NativeImage bakeGradientCircle(int d, float rPhys, int c0, int c1, int c2) {
        NativeImage image = new NativeImage(d, d, false);
        float c = d * 0.5f;
        float invSpan = (rPhys > 0.0f) ? 1.0f / (2.0f * rPhys) : 0.0f;

        for (int y = 0; y < d; y++) {
            float dy = (y + 0.5f) - c;
            for (int x = 0; x < d; x++) {
                float dx = (x + 0.5f) - c;
                float dist = (float) Math.sqrt(dx * dx + dy * dy) - rPhys;
                float outer = clamp01(0.5f - dist);
                if (outer <= 0.0f) {
                    image.setPixel(x, y, 0);
                    continue;
                }
                // Smooth diagonal projection [-r, +r] -> [0, 1]
                float u = clamp01(((dx + dy) * 0.70710678f + rPhys) * invSpan);
                int col = (u < 0.5f)
                    ? lerpArgb(c0, c1, u * 2.0f)
                    : lerpArgb(c1, c2, (u - 0.5f) * 2.0f);
                int a = Math.round(alphaOf(col) * outer);
                image.setPixel(x, y, (a << 24) | (col & 0x00FFFFFF));
            }
        }
        return image;
    }

    public static void drawThemeGradientCircle(GuiGraphicsExtractor extractor, float centerX, float centerY, float radius, float time, int c0, int c1, int c2, float alphaMul) {
        if (radius <= 0.0f || alphaMul <= 0.01f) return;
        float gs = guiScale();
        int diam = (int) Math.ceil(radius * 2.0f * gs);
        int d = Math.max(8, ((diam + 3) / 4) * 4);
        float rPhys = d * 0.5f - 1.0f;
        float quad = radius * 2.0f * d / (d - 2.0f);

        LOOKUP.set(d, d, Math.round(rPhys * 100.0f), 0, c0, c1, c2, 0, false, (byte) 2);
        Baked baked = CACHE.get(LOOKUP);
        if (baked == null) {
            evictIfNeeded();
            baked = registerAndCache(d, d, bakeGradientCircle(d, rPhys, c0, c1, c2));
        }

        int tintA = Math.max(0, Math.min(255, Math.round(255.0f * alphaMul)));
        int tint = (tintA << 24) | 0x00FFFFFF;
        float angle = time * 1.1f;
        Matrix3x2fStack pose = extractor.pose();
        pose.pushMatrix();
        pose.translate(centerX, centerY);
        pose.rotate(angle);
        pose.scale(quad / baked.width, quad / baked.height);
        extractor.blit(RenderPipelines.GUI_TEXTURED, baked.id, -baked.width / 2, -baked.height / 2, 0.0f, 0.0f, baked.width, baked.height, baked.width, baked.height, tint);
        pose.popMatrix();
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
        if (w <= 0.0f || h <= 0.0f || alphaOf(color) == 0) return;
        if (w <= h) {
            drawRoundedRect(extractor, x, y, w, h, h * 0.5f, color);
            return;
        }
        float r = h * 0.5f;
        drawCircleSdf(extractor, x + r, y + r, r, color);
        drawCircleSdf(extractor, x + w - r, y + r, r, color);
        int midX1 = Math.round(x + r);
        int midX2 = Math.round(x + w - r);
        int midY1 = Math.round(y);
        int midY2 = Math.round(y + h);
        if (midX2 > midX1 && midY2 > midY1) {
            extractor.fill(midX1, midY1, midX2, midY2, color);
        }
    }

    public static double animate(double target, double current, double speed) {
        return current + (target - current) * speed;
    }

    public static float easeOutCubic(float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        float u = 1.0f - t;
        return 1.0f - u * u * u;
    }

    public static float easeOutQuart(float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        float u = 1.0f - t;
        float u2 = u * u;
        return 1.0f - u2 * u2;
    }

    public static float easeOutBack(float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        float c1 = 1.70158f;
        float c3 = c1 + 1.0f;
        float u = t - 1.0f;
        float u2 = u * u;
        return 1.0f + c3 * u2 * u + c1 * u2;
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

    private static NativeImage bakeChevronImage(int w, int h, float cx, float cy, float ps, float pth) {
        NativeImage image = new NativeImage(w, h, false);
        float halfTh = pth * 0.5f;
        float p1x = cx - ps;
        float p1y = cy - 1.4f * ps;
        float tipx = cx + ps;
        float tipy = cy;
        float p3x = cx - ps;
        float p3y = cy + 1.4f * ps;

        float ba1x = tipx - p1x;
        float ba1y = tipy - p1y;
        float ba1LenSq = ba1x * ba1x + ba1y * ba1y;

        float ba2x = p3x - tipx;
        float ba2y = p3y - tipy;
        float ba2LenSq = ba2x * ba2x + ba2y * ba2y;

        for (int y = 0; y < h; y++) {
            float py = y + 0.5f;
            for (int x = 0; x < w; x++) {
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
                int alpha = Math.round(255.0f * cov);
                image.setPixel(x, y, (alpha << 24) | 0x00FFFFFF);
            }
        }
        return image;
    }

    public static void drawChevron(GuiGraphicsExtractor extractor, float cx, float cy, float s, float thickness, int color) {
        if (alphaOf(color) <= 0 || s <= 0.0f) return;
        float gs = guiScale();
        float ps = s * gs;
        float pth = thickness * gs;
        float halfTh = pth * 0.5f;
        int halfW = (int) Math.ceil(ps + halfTh + 2.0f);
        int halfH = (int) Math.ceil(1.4f * ps + halfTh + 2.0f);
        int w = Math.max(4, halfW * 2);
        int h = Math.max(4, halfH * 2);

        LOOKUP.set(w, h, Math.round(ps * 100.0f), Math.round(pth * 100.0f), WHITE, WHITE, 0, 0, false, (byte) 1);
        Baked baked = CACHE.get(LOOKUP);
        if (baked == null) {
            evictIfNeeded();
            NativeImage img = bakeChevronImage(w, h, w * 0.5f, h * 0.5f, ps, pth);
            Identifier id = Identifier.fromNamespaceAndPath("fallbackcgui", "sdf/s" + (textureCounter++));
            baked = new Baked(id, img);
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.getTextureManager() != null) {
                mc.getTextureManager().register(id, baked);
            }
            CACHE.put(new Key(LOOKUP), baked);
            cacheBytes += (long) w * h * 4L;
        }
        float lw = w / gs;
        float lh = h / gs;
        blitBaked(extractor, baked, cx - lw * 0.5f, cy - lh * 0.5f, lw, lh, color);
    }
}

