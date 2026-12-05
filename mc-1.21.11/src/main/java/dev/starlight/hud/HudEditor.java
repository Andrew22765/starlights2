package dev.starlight.hud;

import dev.starlight.gui.Ui;
import dev.starlight.module.ModuleConfig;
import dev.starlight.module.impl.AccentModule;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Редактор плашек: откройте чат, дважды кликните по плашке — её можно тащить мышью,
 * тянуть за правый нижний угол (больше/меньше), а если отпустить поверх другой плашки — они поменяются местами.
 */
public final class HudEditor {
    private static HudModule selected, dragging, lastClicked;
    private static int mode;                 // 0 — ничего, 1 — перенос, 2 — размер
    private static boolean wasDown;
    private static long lastClickAt;
    private static int offX, offY;
    private static float startPx, startPy, startScale;
    private static double startDist;

    private HudEditor() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof ChatScreen)) return;
            selected = null; dragging = null; lastClicked = null; mode = 0; wasDown = false;
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> frame(MinecraftClient.getInstance(), ctx, mx, my));
        });
    }

    private static boolean inHandle(HudModule h, int mx, int my) {
        return mx >= h.boundX + h.boundW - 8 && mx <= h.boundX + h.boundW + 4
            && my >= h.boundY + h.boundH - 8 && my <= h.boundY + h.boundH + 4;
    }

    private static void frame(MinecraftClient mc, DrawContext ctx, int mx, int my) {
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        boolean down = GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        HudModule hit = HudManager.at(mx, my);

        if (down && !wasDown) press(hit, mx, my);
        if (down && mode == 1 && dragging != null) {
            int nx = Math.max(0, Math.min(mx - offX, sw - dragging.boundW));
            int ny = Math.max(0, Math.min(my - offY, sh - dragging.boundH));
            dragging.px = (float) nx / sw;
            dragging.py = (float) ny / sh;
        } else if (down && mode == 2 && selected != null) {
            double d = Math.hypot(mx - selected.boundX, my - selected.boundY);
            selected.scale = Math.max(0.5f, Math.min(3f, (float) (startScale * d / startDist)));
        }
        if (!down && wasDown) release();
        wasDown = down;

        int accent = 0xFF000000 | (AccentModule.accent() & 0xFFFFFF);
        List<HudModule> v = HudManager.visible();
        for (HudModule h : v) {
            boolean sel = h == selected;
            outline(ctx, h.boundX - 1, h.boundY - 1, h.boundW + 2, h.boundH + 2, sel ? accent : (h == hit ? 0xCCFFFFFF : 0x55FFFFFF));
            if (sel) ctx.fill(h.boundX + h.boundW - 4, h.boundY + h.boundH - 4, h.boundX + h.boundW + 4, h.boundY + h.boundH + 4, accent);
        }

        String hint = selected != null
            ? selected.name + ": тащите — перенести, правый нижний угол — размер, отпустите на другой плашке — поменять местами"
            : (v.isEmpty() ? null : "Двойной клик по плашке — редактировать");
        if (hint != null) {
            int w = mc.textRenderer.getWidth(hint) + 14;
            Ui.panel(ctx, (sw - w) / 2, 4, w, 16, 6, 0xAA141432, 0xAA181838, 0x44FFFFFF);
            ctx.drawCenteredTextWithShadow(mc.textRenderer, hint, sw / 2, 8, 0xFFFFFFFF);
        }
    }

    private static void press(HudModule hit, int mx, int my) {
        long now = System.currentTimeMillis();
        if (hit != null && hit == lastClicked && now - lastClickAt < 400) {
            selected = hit;
            lastClicked = null;
        } else {
            lastClicked = hit;
            lastClickAt = now;
        }
        if (selected == null) return;
        if (inHandle(selected, mx, my)) {
            mode = 2;
            startScale = selected.scale;
            startDist = Math.max(8, Math.hypot(mx - selected.boundX, my - selected.boundY));
        } else if (hit == selected) {
            mode = 1;
            dragging = selected;
            offX = mx - selected.boundX;
            offY = my - selected.boundY;
            startPx = selected.px;
            startPy = selected.py;
        } else if (hit == null) {
            selected = null;
        }
    }

    private static void release() {
        if (mode == 1 && dragging != null) {
            int cx = dragging.boundX + dragging.boundW / 2, cy = dragging.boundY + dragging.boundH / 2;
            HudModule other = null;
            for (HudModule h : HudManager.visible()) {
                if (h != dragging && cx >= h.boundX && cx < h.boundX + h.boundW && cy >= h.boundY && cy < h.boundY + h.boundH) other = h;
            }
            if (other != null) {                       // поменять местами
                float ox = other.px, oy = other.py;
                other.px = startPx; other.py = startPy;
                dragging.px = ox; dragging.py = oy;
            }
        }
        mode = 0;
        dragging = null;
        ModuleConfig.save();
    }

    private static void outline(DrawContext ctx, int x, int y, int w, int h, int col) {
        ctx.fill(x, y, x + w, y + 1, col);
        ctx.fill(x, y + h - 1, x + w, y + h, col);
        ctx.fill(x, y + 1, x + 1, y + h - 1, col);
        ctx.fill(x + w - 1, y + 1, x + w, y + h - 1, col);
    }
}
