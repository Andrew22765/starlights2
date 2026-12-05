package dev.starlight.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

public class ArmorElement extends HudModule {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public ArmorElement() { super("Armor", 0.80f, 0.70f, true); }

    private List<ItemStack> stacks(MinecraftClient mc, boolean editing) {
        List<ItemStack> out = new ArrayList<>();
        if (mc.player != null) for (EquipmentSlot s : SLOTS) {
            ItemStack st = mc.player.getEquippedStack(s);
            if (!st.isEmpty()) out.add(st);
        }
        if (out.isEmpty() && editing) { out.add(new ItemStack(Items.DIAMOND_HELMET)); out.add(new ItemStack(Items.DIAMOND_CHESTPLATE)); }
        return out;
    }

    private static String dur(ItemStack st) {
        if (!st.isDamageable()) return "";
        int max = st.getMaxDamage();
        return (max - st.getDamage()) * 100 / Math.max(1, max) + "%";
    }

    @Override public int width(MinecraftClient mc, boolean editing) {
        return stacks(mc, editing).isEmpty() ? 0 : 8 + 16 + 4 + textW(mc, "100%") + 4;
    }

    @Override public int height(MinecraftClient mc, boolean editing) {
        int n = stacks(mc, editing).size();
        return n == 0 ? 0 : n * 18 + 4;
    }

    @Override public void draw(MinecraftClient mc, DrawContext ctx, boolean editing) {
        List<ItemStack> list = stacks(mc, editing);
        plate(ctx, width(mc, editing), height(mc, editing));
        int y = 3;
        for (ItemStack st : list) {
            ctx.drawItem(st, 4, y);
            String d = dur(st);
            if (!d.isEmpty()) {
                int pct = Integer.parseInt(d.replace("%", ""));
                ctx.drawTextWithShadow(mc.textRenderer, d, 24, y + 4, pct > 50 ? 0xFF7CFC8A : pct > 20 ? 0xFFFFD166 : 0xFFFF6B6B);
            }
            y += 18;
        }
    }
}
