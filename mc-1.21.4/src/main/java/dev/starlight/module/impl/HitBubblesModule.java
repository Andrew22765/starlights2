package dev.starlight.module.impl;

import dev.starlight.module.*;
import dev.starlight.module.Module;
import dev.starlight.render.Draw;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Расширяющиеся фиолетовые кольца вокруг цели при ударе. */
public class HitBubblesModule extends Module {
    private static final float LIFE = 14f; // тиков

    private record Ring(Vec3d pos, double height, long start) {}
    private final List<Ring> rings = new ArrayList<>();

    public HitBubblesModule() { super("Hit Bubbles", Category.VISUALS); }

    @Override
    public void onAttack(MinecraftClient mc, Entity t) {
        if (mc.world == null) return;
        rings.add(new Ring(t.getPos(), t.getHeight(), mc.world.getTime()));
        for (int i = 0; i < 10; i++) { // розовые осколки
            double a = Math.random() * Math.PI * 2;
            mc.world.addParticle(ParticleTypes.END_ROD, t.getX(), t.getY() + t.getHeight() * 0.5, t.getZ(),
                Math.cos(a) * 0.1, Math.random() * 0.08, Math.sin(a) * 0.1);
        }
    }

    @Override
    public void onRender(MinecraftClient mc, WorldRenderContext ctx) {
        if (mc.world == null || rings.isEmpty()) return;
        float td = ctx.tickCounter().getTickDelta(false);
        double now = mc.world.getTime() + td;

        rings.removeIf(r -> now - r.start() > LIFE);
        for (Ring r : rings) {
            float p = (float) ((now - r.start()) / LIFE);          // 0..1
            float size = 0.5f + p * 1.3f;
            int alpha = (int) (200 * (1 - p));
            if (alpha <= 0) continue;
            float spin = (float) (now * 0.35);
            Draw.flat(ctx, Draw.RING, r.pos().add(0, r.height() * 0.30, 0), size, spin,
                (alpha << 24) | 0xB46CFF);
            Draw.flat(ctx, Draw.RING, r.pos().add(0, r.height() * 0.70, 0), size * 0.8f, -spin,
                (alpha << 24) | 0xFF7AE8);
        }
    }
}
