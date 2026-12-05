package dev.starlight.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class TotemsElement extends HudModule {
    public TotemsElement() { super("Totems", 0.01f, 0.70f, false); }

    private int count(MinecraftClient mc) {
        int n = 0;
        if (mc.player != null) {
            var inv = mc.player.getInventory();
            for (int i = 0; i < inv.size(); i++) {
                ItemStack s = inv.getStack(i);
                if (s.isOf(Items.TOTEM_OF_UNDYING)) n += s.getCount();
            }
        }
        return n;
    }

    @Override public int width(MinecraftClient mc, boolean editing) { return mc.player == null ? 0 : 8 + 16 + 4 + textW(mc, "x" + count(mc)) + 4; }

    @Override public int height(MinecraftClient mc, boolean editing) { return mc.player == null ? 0 : 24; }

    @Override public void draw(MinecraftClient mc, DrawContext ctx, boolean editing) {
        plate(ctx, width(mc, editing), 24);
        ctx.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), 4, 4);
        int n = count(mc);
        ctx.drawTextWithShadow(mc.textRenderer, "x" + n, 24, 8, n == 0 ? 0xFFFF6B6B : 0xFFFFFFFF);
    }
}
