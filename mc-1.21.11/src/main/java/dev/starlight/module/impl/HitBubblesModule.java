package dev.starlight.module.impl;

import dev.starlight.module.*;
import dev.starlight.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleTypes;

/** Расходящиеся кольца из светящихся частиц вокруг цели при ударе. */
public class HitBubblesModule extends Module {
    public HitBubblesModule() { super("Hit Bubbles", Category.VISUALS); }

    @Override
    public void onAttack(MinecraftClient mc, Entity t) {
        if (mc.world == null) return;
        for (int ring = 0; ring < 3; ring++) {
            double y = t.getY() + t.getHeight() * (0.2 + 0.3 * ring);
            double speed = 0.10 + ring * 0.05;
            for (int i = 0; i < 28; i++) {
                double a = i * Math.PI * 2 / 28;
                mc.world.addParticleClient(ParticleTypes.END_ROD,
                    t.getX(), y, t.getZ(), Math.cos(a) * speed, 0.0, Math.sin(a) * speed);
            }
        }
        for (int i = 0; i < 10; i++) { // осколки вверх
            double a = Math.random() * Math.PI * 2;
            mc.world.addParticleClient(ParticleTypes.END_ROD,
                t.getX(), t.getY() + t.getHeight() * 0.5, t.getZ(),
                Math.cos(a) * 0.08, 0.05 + Math.random() * 0.08, Math.sin(a) * 0.08);
        }
    }
}
