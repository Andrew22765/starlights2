package dev.starlight.module.impl;

import dev.starlight.module.*;
import dev.starlight.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleTypes;

public class ParticlesModule extends Module {
    public ParticlesModule() { super("Particles", Category.VISUALS); }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) return;
        var r = mc.world.random;
        for (int i = 0; i < 2; i++) {
            mc.world.addParticleClient(ParticleTypes.END_ROD,
                mc.player.getX() + (r.nextDouble() - 0.5) * 24,
                mc.player.getY() + r.nextDouble() * 8,
                mc.player.getZ() + (r.nextDouble() - 0.5) * 24,
                0, -0.01, 0);
        }
    }
}
