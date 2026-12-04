package dev.starlight.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;

import java.util.ArrayList;
import java.util.List;

public class EffectsElement extends HudModule {
    public EffectsElement() { super("Effects", 0.01f, 0.30f, true); }

    private List<String> lines(MinecraftClient mc, boolean editing) {
        List<String> out = new ArrayList<>();
        if (mc.player != null) {
            for (StatusEffectInstance e : mc.player.getStatusEffects()) {
                String name = e.getEffectType().value().getName().getString();
                if (e.getAmplifier() > 0) name += " " + (e.getAmplifier() + 1);
                int s = e.getDuration() / 20;
                out.add(name + "  " + (e.getDuration() < 0 ? "inf" : (s / 60) + ":" + String.format("%02d", s % 60)));
            }
        }
        if (out.isEmpty() && editing) { out.add("Скорость 2  1:23"); out.add("Сила  0:45"); }
        return out;
    }

    @Override public int width(MinecraftClient mc, boolean editing) {
        int w = 0;
        for (String l : lines(mc, editing)) w = Math.max(w, textW(mc, l));
        return w == 0 ? 0 : w + 16;
    }

    @Override public int height(MinecraftClient mc, boolean editing) {
        int n = lines(mc, editing).size();
        return n == 0 ? 0 : n * 11 + 8;
    }

    @Override public void draw(MinecraftClient mc, DrawContext ctx, boolean editing) {
        plate(ctx, width(mc, editing), height(mc, editing));
        int y = 5;
        for (String l : lines(mc, editing)) { ctx.drawTextWithShadow(mc.textRenderer, l, 8, y, 0xFFFFFFFF); y += 11; }
    }
}
