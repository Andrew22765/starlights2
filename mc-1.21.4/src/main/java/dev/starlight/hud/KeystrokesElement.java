package dev.starlight.hud;

import dev.starlight.gui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public class KeystrokesElement extends HudModule {
    public KeystrokesElement() { super("Keystrokes", 0.01f, 0.42f, false); }

    @Override public int width(MinecraftClient mc, boolean editing) { return 52; }

    @Override public int height(MinecraftClient mc, boolean editing) { return 66; }

    private void key(MinecraftClient mc, DrawContext ctx, String label, int x, int y, int w, int h, boolean pressed) {
        Ui.panel(ctx, x, y, w, h, 4, pressed ? 0xCCFFFFFF : 0x77141432, pressed ? 0xCCDDDDEE : 0x77181838, 0x44FFFFFF);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, label, x + w / 2, y + (h - 8) / 2, pressed ? 0xFF141432 : 0xFFFFFFFF);
    }

    @Override public void draw(MinecraftClient mc, DrawContext ctx, boolean editing) {
        var o = mc.options;
        key(mc, ctx, "W", 18, 0, 16, 16, o.forwardKey.isPressed());
        key(mc, ctx, "A", 0, 18, 16, 16, o.leftKey.isPressed());
        key(mc, ctx, "S", 18, 18, 16, 16, o.backKey.isPressed());
        key(mc, ctx, "D", 36, 18, 16, 16, o.rightKey.isPressed());
        key(mc, ctx, "ЛКМ", 0, 36, 25, 16, o.attackKey.isPressed());
        key(mc, ctx, "ПКМ", 27, 36, 25, 16, o.useKey.isPressed());
        key(mc, ctx, "-", 0, 54, 52, 12, o.jumpKey.isPressed());
    }
}
