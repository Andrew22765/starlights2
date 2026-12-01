package dev.starlight.module.impl;

import dev.starlight.module.*;
import dev.starlight.module.Module;
import dev.starlight.render.Draw;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

/** Звёзды, вращающиеся вокруг последней атакованной цели. */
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
    public void onRender(MinecraftClient mc, WorldRenderContext ctx) {
        if (mc.world == null || target == null || !target.isAlive()) return;
        long left = until - System.currentTimeMillis();
        if (left <= 0) { target = null; return; }

        float td = ctx.tickCounter().getTickDelta(false);
        double t = (mc.world.getTime() + td) * 0.12;
        Vec3d base = target.getLerpedPos(td);
        int alpha = (int) (255 * Math.min(1f, left / 500f));

        int stars = 5;
        for (int i = 0; i < stars; i++) {
            double a = t + i * Math.PI * 2 / stars;
            double y = target.getHeight() * (0.55 + 0.35 * Math.sin(t * 1.5 + i));
            Vec3d p = base.add(Math.cos(a) * 0.75, y, Math.sin(a) * 0.75);
            int color = (i % 2 == 0) ? 0xFF6EE7 : 0xB98CFF;
            Draw.billboard(ctx, Draw.STAR, p, 0.22f, (float) (t * 2 + i), (alpha << 24) | color);
        }
    }
}
