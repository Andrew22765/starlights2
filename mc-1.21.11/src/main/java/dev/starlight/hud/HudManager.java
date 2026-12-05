package dev.starlight.hud;

import dev.starlight.module.Module;
import dev.starlight.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;

import java.util.ArrayList;
import java.util.List;

/** Рисует все включённые плашки на экране игры и хранит их положение. */
public final class HudManager {
    private HudManager() {}

    public static List<HudModule> all() {
        List<HudModule> out = new ArrayList<>();
        for (Module m : ModuleManager.MODULES) if (m instanceof HudModule h) out.add(h);
        return out;
    }

    /** Плашки, которые сейчас видны (включены и есть что показать). */
    public static List<HudModule> visible() {
        List<HudModule> out = new ArrayList<>();
        for (HudModule h : all()) if (h.isEnabled() && h.boundW > 0) out.add(h);
        return out;
    }

    /** Верхняя плашка под курсором. */
    public static HudModule at(double mx, double my) {
        List<HudModule> v = visible();
        for (int i = v.size() - 1; i >= 0; i--) {
            HudModule h = v.get(i);
            if (mx >= h.boundX && mx < h.boundX + h.boundW && my >= h.boundY && my < h.boundY + h.boundH) return h;
        }
        return null;
    }

    public static void render(MinecraftClient mc, DrawContext ctx) {
        boolean show = mc.player != null && !mc.options.hudHidden;
        boolean editing = mc.currentScreen instanceof ChatScreen;
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        for (HudModule h : all()) {
            if (!show || !h.isEnabled()) { h.boundW = 0; continue; }
            int w = h.width(mc, editing), hh = h.height(mc, editing);
            if (w <= 0 || hh <= 0) { h.boundW = 0; continue; }
            int bw = Math.round(w * h.scale), bh = Math.round(hh * h.scale);
            int x = Math.max(0, Math.min(Math.round(h.px * sw), sw - bw));
            int y = Math.max(0, Math.min(Math.round(h.py * sh), sh - bh));
            h.boundX = x; h.boundY = y; h.boundW = bw; h.boundH = bh;
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate((float) x, (float) y);
            ctx.getMatrices().scale(h.scale, h.scale);
            h.draw(mc, ctx, editing);
            ctx.getMatrices().popMatrix();
        }
    }
}
