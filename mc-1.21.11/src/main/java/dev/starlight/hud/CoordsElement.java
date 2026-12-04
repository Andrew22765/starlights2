package dev.starlight.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public class CoordsElement extends HudModule {
    private static final String[] DIRS = {"S (+Z)", "W (-X)", "N (-Z)", "E (+X)"};

    public CoordsElement() { super("Coordinates", 0.01f, 0.09f, true); }

    private String l1(MinecraftClient mc) {
        return "XYZ  " + (int) Math.floor(mc.player.getX()) + "  " + (int) Math.floor(mc.player.getY()) + "  " + (int) Math.floor(mc.player.getZ());
    }

    private String l2(MinecraftClient mc) {
        int d = Math.floorMod((int) Math.floor(mc.player.getYaw() / 90f + 0.5f), 4);
        return "Взгляд  " + DIRS[d];
    }

    @Override public int width(MinecraftClient mc, boolean editing) {
        return mc.player == null ? 0 : 16 + Math.max(textW(mc, l1(mc)), textW(mc, l2(mc)));
    }

    @Override public int height(MinecraftClient mc, boolean editing) { return mc.player == null ? 0 : 30; }

    @Override public void draw(MinecraftClient mc, DrawContext ctx, boolean editing) {
        plate(ctx, width(mc, editing), 30);
        ctx.drawTextWithShadow(mc.textRenderer, l1(mc), 8, 5, 0xFFFFFFFF);
        ctx.drawTextWithShadow(mc.textRenderer, l2(mc), 8, 17, 0xFFBBBBDD);
    }
}
