package dev.starlight.module.impl;

import dev.starlight.module.*;
import dev.starlight.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleTypes;

/** Светящиеся «звёзды» вращаются вокруг последней атакованной цели. */
public class TargetEspModule extends Module {
    private Entity target;
    private long until;

    public TargetEspModule() { super("Target ESP", Category.VISUALS); }

    @Override
    public void onAttack(MinecraftClient mc, Entity t) {
        target = t;
        until = System.currentTimeMillis() + 4000;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.world == null || target == null || !target.isAlive()
                || System.currentTimeMillis() > until) return;
        double t = mc.world.getTime() * 0.25;
        for (int i = 0; i < 4; i++) {
            double a = t + i * Math.PI * 2 / 4;
            double h = target.getHeight() * (0.55 + 0.35 * Math.sin(t * 1.5 + i));
            mc.world.addParticleClient(ParticleTypes.END_ROD,
                target.getX() + Math.cos(a) * 0.75,
                target.getY() + h,
                target.getZ() + Math.sin(a) * 0.75, 0, 0, 0);
        }
    }
}
