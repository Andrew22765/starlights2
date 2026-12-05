package dev.starlight.gui;

import dev.starlight.module.impl.RoundedUiModule;
import net.minecraft.client.gui.DrawContext;

/** Общий «стеклянный» стиль: скруглённые панели, пилюли, свечение, переключатели. Только ctx.fill. */
public final class Ui {
    private Ui() {}

    public static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = (int) (((a >>> 24) & 255) * (1 - t) + ((b >>> 24) & 255) * t);
        int rr = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int gg = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bb = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (aa << 24) | (rr << 16) | (gg << 8) | bb;
    }

    private static int inset(int ci, int r) {
        if (ci >= r) return 0;
        double dy = r - ci - 0.5;
        return r - (int) Math.round(Math.sqrt(Math.max(0, (double) r * r - dy * dy)));
    }

    /** Скруглённая панель с вертикальным градиентом и тонкой рамкой (border с альфой 0 = без рамки). */
    public static void panel(DrawContext ctx, int x, int y, int w, int h, int r, int top, int bottom, int border) {
        panelFixed(ctx, x, y, w, h, RoundedUiModule.scale(r), top, bottom, border);
    }

    /** Панель с точным радиусом (не зависит от функции Rounded UI). */
    public static void panelFixed(DrawContext ctx, int x, int y, int w, int h, int r, int top, int bottom, int border) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        boolean hasBorder = (border >>> 24) != 0;
        for (int i = 0; i < h; i++) {
            int ci = Math.min(i, h - 1 - i);
            int a = inset(ci, r);
            int col = lerp(top, bottom, h <= 1 ? 0f : (float) i / (h - 1));
            int yy = y + i;
            if (!hasBorder) { ctx.fill(x + a, yy, x + w - a, yy + 1, col); continue; }
            if (ci == 0) { ctx.fill(x + a, yy, x + w - a, yy + 1, border); continue; }
            int bw = Math.max(1, a - inset(ci + 1, r));
            ctx.fill(x + a, yy, x + a + bw, yy + 1, border);
            ctx.fill(x + w - a - bw, yy, x + w - a, yy + 1, border);
            if (x + a + bw < x + w - a - bw) ctx.fill(x + a + bw, yy, x + w - a - bw, yy + 1, col);
        }
    }

    /** Закрашенный круг (всегда круглый). */
    public static void disc(DrawContext ctx, int cx, int cy, int r, int color) {
        double ro = r + 0.5;
        for (int dy = -r; dy <= r; dy++) {
            int ow = (int) Math.round(Math.sqrt(Math.max(0, ro * ro - (double) dy * dy)));
            ctx.fill(cx - ow, cy + dy, cx + ow, cy + dy + 1, color);
        }
    }

    /** Плавный переключатель: t = 0 (выкл) … 1 (вкл); accentRgb — цвет во включённом состоянии. */
    public static void toggleSmooth(DrawContext ctx, int x, int y, float t, int accentRgb) {
        int on = 0xFF000000 | (accentRgb & 0xFFFFFF);
        panelFixed(ctx, x, y, 30, 16, 8, lerp(0x66FFFFFF, on, t), lerp(0x44FFFFFF, on, t), lerp(0x66FFFFFF, 0xFFFFFFFF, t));
        int kx = x + 2 + Math.round(t * 14);
        disc(ctx, kx + 6, y + 8, 6, lerp(0xFFD9D9EE, 0xFFFFFFFF, t));
    }

    /** Кнопка в стиле Minecraft (чёрная обводка, светлый блик, тёмный низ) со скруглёнными углами. */
    public static void mcButton(DrawContext ctx, int x, int y, int w, int h, int r, boolean hover, boolean active) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        int outline = hover && active ? 0xFFFFFFFF : 0xFF000000;
        int fill = !active ? 0xFF2B2B2B : hover ? 0xFF808080 : 0xFF6F6F6F;
        int light = 0xFFAAAAAA, dark = 0xFF555555;
        for (int i = 0; i < h; i++) {
            int ci = Math.min(i, h - 1 - i);
            int a = inset(ci, r);
            int yy = y + i;
            if (ci == 0) { ctx.fill(x + a, yy, x + w - a, yy + 1, outline); continue; }
            int bw = Math.max(1, a - inset(ci + 1, r));
            ctx.fill(x + a, yy, x + a + bw, yy + 1, outline);
            ctx.fill(x + w - a - bw, yy, x + w - a, yy + 1, outline);
            int xi = x + a + bw, xe = x + w - a - bw;
            if (xi >= xe) continue;
            boolean top = i == 1, bottom = i >= h - 3;
            if (active && top) { ctx.fill(xi, yy, xe, yy + 1, light); continue; }
            ctx.fill(xi, yy, xe, yy + 1, active && bottom ? dark : fill);
            if (active && !bottom) ctx.fill(xi, yy, xi + 1, yy + 1, light);   // блик слева
        }
    }

    /** Кнопка-пилюля. */
    public static void pill(DrawContext ctx, int x, int y, int w, int h, float hov) {
        int top = lerp(0x40FFFFFF, 0x88FFFFFF, hov), bot = lerp(0x22FFFFFF, 0x55FFFFFF, hov);
        panel(ctx, x, y, w, h, h / 2, top, bot, lerp(0x40FFFFFF, 0x99FFFFFF, hov));
    }

    /** Переключатель (как в мобильных ОС). */
    public static void toggle(DrawContext ctx, int x, int y, boolean on) {
        panel(ctx, x, y, 16, 9, 4, on ? 0xFFFFFFFF : 0x55FFFFFF, on ? 0xFFE3D6FF : 0x33FFFFFF, 0);
        int kx = on ? x + 8 : x + 1;
        panel(ctx, kx, y + 1, 7, 7, 3, on ? 0xFF8B5CF6 : 0xFFFFFFFF, on ? 0xFF6D3FE0 : 0xFFDDD3F5, 0);
    }

    /** Кольцо между радиусами rIn и rOut. */
    public static void ring(DrawContext ctx, int cx, int cy, int rIn, int rOut, int col) {
        double ro = rOut + 0.5, ri = rIn + 0.5;
        for (int dy = -rOut; dy <= rOut; dy++) {
            int ow = (int) Math.round(Math.sqrt(Math.max(0, ro * ro - (double) dy * dy)));
            int y = cy + dy;
            if (Math.abs(dy) <= rIn) {
                int iw = (int) Math.round(Math.sqrt(Math.max(0, ri * ri - (double) dy * dy)));
                if (iw >= ow) iw = ow - 1;
                ctx.fill(cx - ow, y, cx - iw, y + 1, col);
                ctx.fill(cx + iw, y, cx + ow, y + 1, col);
            } else {
                ctx.fill(cx - ow, y, cx + ow, y + 1, col);
            }
        }
    }

    private static int fade(int c, float f) {
        return (Math.round(((c >>> 24) & 255) * Math.max(0f, Math.min(1f, f))) << 24) | (c & 0xFFFFFF);
    }

    /** Тёмный стеклянный круг (как на экране блокировки); fade — общая прозрачность 0..1. */
    public static void dark(DrawContext ctx, int cx, int cy, int r, float hov, float fade) {
        int top = fade(lerp(0x70303058, 0xB04A4A90, hov), fade), bot = fade(lerp(0x80101026, 0x90303068, hov), fade);
        int rr = r - 1;
        double ro = rr + 0.5;
        for (int dy = -rr; dy <= rr; dy++) {
            int ow = (int) Math.round(Math.sqrt(Math.max(0, ro * ro - (double) dy * dy)));
            ctx.fill(cx - ow, cy + dy, cx + ow, cy + dy + 1, lerp(top, bot, (float) (dy + rr) / (2f * rr)));
        }
        ring(ctx, cx, cy, r - 1, r, fade(lerp(0x40FFFFFF, 0x80FFFFFF, hov), fade));
    }

    /** Стеклянный круг со свечением; hov 0..1 — плавное наведение. */
    public static void glass(DrawContext ctx, int cx, int cy, int r, float hov) {
        for (int k = 1; k <= 6; k++) {
            int a = (int) ((0x34 - k * 5) * (0.45f + hov * 1.1f));
            if (a > 0) ring(ctx, cx, cy, r + k - 1, r + k, (a << 24) | 0xA78BFA);
        }
        int top = lerp(0x77FFFFFF, 0xCCFFFFFF, hov), bot = lerp(0x33B9A6FF, 0x77C4B5FD, hov);
        int rr = r - 1;
        double ro = rr + 0.5;
        for (int dy = -rr; dy <= rr; dy++) {
            int ow = (int) Math.round(Math.sqrt(Math.max(0, ro * ro - (double) dy * dy)));
            ctx.fill(cx - ow, cy + dy, cx + ow, cy + dy + 1, lerp(top, bot, (float) (dy + rr) / (2f * rr)));
        }
        ring(ctx, cx, cy, r - 1, r, lerp(0x88FFFFFF, 0xFFFFFFFF, hov));
        ctx.fill(cx - r / 3, cy - r + 3, cx + r / 4, cy - r + 4, 0x77FFFFFF); // блик
    }

    /** Звезда: точка, а у некоторых — «плюс». */
    public static void star(DrawContext ctx, int x, int y, boolean big, int alpha) {
        int c = (alpha << 24) | 0xFFFFFF;
        ctx.fill(x, y, x + 1, y + 1, c);
        if (big) {
            int c2 = ((alpha / 2) << 24) | 0xD9C8FF;
            ctx.fill(x - 1, y, x, y + 1, c2); ctx.fill(x + 1, y, x + 2, y + 1, c2);
            ctx.fill(x, y - 1, x + 1, y, c2); ctx.fill(x, y + 1, x + 1, y + 2, c2);
        }
    }
}
