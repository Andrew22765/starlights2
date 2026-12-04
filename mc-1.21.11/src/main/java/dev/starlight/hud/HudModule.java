package dev.starlight.hud;

import dev.starlight.gui.Ui;
import dev.starlight.module.Category;
import dev.starlight.module.Module;
import dev.starlight.module.impl.AccentModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Экранная плашка: положение (доля экрана) и размер задаются руками в чате (двойной клик по плашке). */
public abstract class HudModule extends Module {
    public float px, py, scale = 1f;
    public int boundX, boundY, boundW, boundH;   // где плашка нарисована в последний раз (в пикселях экрана)

    protected HudModule(String name, float px, float py, boolean on) {
        super(name, Category.HUD);
        this.px = px;
        this.py = py;
        setEnabled(on);
    }

    /** Размер содержимого при масштабе 1; 0 = сейчас нечего показывать. */
    public abstract int width(MinecraftClient mc, boolean editing);
    public abstract int height(MinecraftClient mc, boolean editing);
    /** Рисует содержимое с левого верхнего угла (0, 0). */
    public abstract void draw(MinecraftClient mc, DrawContext ctx, boolean editing);

    protected static void plate(DrawContext ctx, int w, int h) {
        Ui.panel(ctx, 0, 0, w, h, 6, 0x99141432, 0x99181838, (0x66 << 24) | (AccentModule.accent() & 0xFFFFFF));
    }

    protected static int textW(MinecraftClient mc, String s) { return mc.textRenderer.getWidth(s); }
}
