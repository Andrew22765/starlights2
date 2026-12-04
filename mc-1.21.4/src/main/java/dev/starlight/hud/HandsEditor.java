package dev.starlight.hud;

import dev.starlight.gui.Ui;
import dev.starlight.module.ModuleConfig;
import dev.starlight.module.impl.AccentModule;
import dev.starlight.module.impl.HandsModule;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.util.Arm;
import org.lwjgl.glfw.GLFW;

/**
 * Редактор рук: откройте чат, дважды кликните по руке (рамка внизу экрана) — тащите, чтобы переместить,
 * тяните правый нижний угол — размер, отпустите на другой руке — поменять местами.
 */
public final class HandsEditor {
    private static final class Zone {
        final HandsModule.Cfg cfg;
        final boolean main;
        double x, y, w, h;
        Zone(HandsModule.Cfg cfg, boolean main) { this.cfg = cfg; this.main = main; }
        boolean right;                                   // с какой стороны экрана рука по умолчанию
        double baseX(int sw) { return (right ? 0.80 : 0.20) * sw; }
        double baseY(int sh) { return 0.76 * sh; }
        double absX(int sw) { return baseX(sw) + cfg.dx * sw; }
        double absY(int sh) { return baseY(sh) + cfg.dy * sh; }
        boolean contains(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
        boolean inHandle(double mx, double my) { return mx >= x + w - 8 && mx <= x + w + 4 && my >= y + h - 8 && my <= y + h + 4; }
    }

    private static Zone selected, dragging, lastClicked;
    private static int mode;                              // 0 — ничего, 1 — перенос, 2 — размер
    private static boolean wasDown;
    private static long lastClickAt;
    private static double offX, offY, startDx, startDy, startScale, startDist;

    private HandsEditor() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof ChatScreen)) return;
            selected = null; dragging = null; lastClicked = null; mode = 0; wasDown = false;
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> frame(MinecraftClient.getInstance(), ctx, mx, my));
        });
    }

    private static void layout(Zone z, int sw, int sh) {
        double w = 0.36 * sw * z.cfg.scale, h = 0.48 * sh * z.cfg.scale;
        z.w = w; z.h = h;
        z.x = z.absX(sw) - w / 2;
        z.y = z.absY(sh) - h / 2;
    }

    private static void frame(MinecraftClient mc, DrawContext ctx, int mx, int my) {
        if (!HandsModule.active() || mc.player == null) return;
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        boolean rightHanded = mc.player.getMainArm() == Arm.RIGHT;
        Zone a = zone(HandsModule.MAIN, true, rightHanded), b = zone(HandsModule.OFF, false, rightHanded);
        layout(a, sw, sh);
        layout(b, sw, sh);
        Zone[] zs = {b, a};

        boolean down = GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean onHud = HudManager.at(mx, my) != null;
        Zone hit = null;
        if (!onHud) for (Zone z : zs) if (z.contains(mx, my)) hit = z;

        if (down && !wasDown) press(hit, onHud, mx, my);
        if (down && mode == 1 && dragging != null) {
            dragging.cfg.dx = (float) ((mx - offX - dragging.baseX(sw) + dragging.w / 2) / sw);
            dragging.cfg.dy = (float) ((my - offY - dragging.baseY(sh) + dragging.h / 2) / sh);
        } else if (down && mode == 2 && selected != null) {
            double d = Math.hypot(mx - selected.x, my - selected.y);
            selected.cfg.scale = Math.max(0.4f, Math.min(2.5f, (float) (startScale * d / startDist)));
        }
        if (!down && wasDown) release(a, b, sw, sh);
        wasDown = down;

        int accent = 0xFF000000 | (AccentModule.accent() & 0xFFFFFF);
        for (Zone z : zs) {
            boolean sel = z == selected;
            int col = sel ? accent : (z == hit ? 0xCCFFFFFF : 0x44FFFFFF);
            int x = (int) z.x, y = (int) z.y, w = (int) z.w, h = (int) z.h;
            ctx.fill(x, y, x + w, y + 1, col);
            ctx.fill(x, y + h - 1, x + w, y + h, col);
            ctx.fill(x, y + 1, x + 1, y + h - 1, col);
            ctx.fill(x + w - 1, y + 1, x + w, y + h - 1, col);
            ctx.drawTextWithShadow(mc.textRenderer, z.main ? "Основная рука" : "Вторая рука", x + 4, y + 4, sel ? accent : 0xAAFFFFFF);
            if (sel) ctx.fill(x + w - 4, y + h - 4, x + w + 4, y + h + 4, accent);
        }

        String hint = selected != null
            ? (selected.main ? "Основная рука" : "Вторая рука") + ": тащите — перенести, правый нижний угол — размер, отпустите на другой руке — поменять местами"
            : "Двойной клик по руке — редактировать";
        int w = mc.textRenderer.getWidth(hint) + 14;
        Ui.panel(ctx, (sw - w) / 2, 24, w, 16, 6, 0xAA141432, 0xAA181838, 0x44FFFFFF);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, hint, sw / 2, 28, 0xFFFFFFFF);
    }

    private static Zone ZA, ZB;
    private static Zone zone(HandsModule.Cfg cfg, boolean main, boolean rightHanded) {
        Zone z = main ? ZA : ZB;
        if (z == null) { z = new Zone(cfg, main); if (main) ZA = z; else ZB = z; }
        z.right = main == rightHanded;
        return z;
    }

    private static void press(Zone hit, boolean onHud, int mx, int my) {
        if (onHud) { selected = null; return; }
        long now = System.currentTimeMillis();
        if (hit != null && hit == lastClicked && now - lastClickAt < 400) {
            selected = hit;
            lastClicked = null;
        } else {
            lastClicked = hit;
            lastClickAt = now;
        }
        if (selected == null) return;
        if (selected.inHandle(mx, my)) {
            mode = 2;
            startScale = selected.cfg.scale;
            startDist = Math.max(8, Math.hypot(mx - selected.x, my - selected.y));
        } else if (hit == selected) {
            mode = 1;
            dragging = selected;
            offX = mx - selected.x;
            offY = my - selected.y;
            startDx = selected.cfg.dx;
            startDy = selected.cfg.dy;
        } else if (hit == null) {
            selected = null;
        }
    }

    private static void release(Zone a, Zone b, int sw, int sh) {
        if (mode == 1 && dragging != null) {
            Zone other = dragging == a ? b : a;
            double cx = dragging.x + dragging.w / 2, cy = dragging.y + dragging.h / 2;
            if (other.contains(cx, cy)) {                       // поменять местами
                double startX = dragging.baseX(sw) + startDx * sw, startY = dragging.baseY(sh) + startDy * sh;
                double oX = other.absX(sw), oY = other.absY(sh);
                dragging.cfg.dx = (float) ((oX - dragging.baseX(sw)) / sw);
                dragging.cfg.dy = (float) ((oY - dragging.baseY(sh)) / sh);
                other.cfg.dx = (float) ((startX - other.baseX(sw)) / sw);
                other.cfg.dy = (float) ((startY - other.baseY(sh)) / sh);
            }
        }
        mode = 0;
        dragging = null;
        ModuleConfig.save();
    }
}
