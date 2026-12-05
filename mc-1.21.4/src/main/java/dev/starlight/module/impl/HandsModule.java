package dev.starlight.module.impl;

import dev.starlight.module.Category;
import dev.starlight.module.Module;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;

import java.util.Properties;

/** Руки от первого лица: положение и размер каждой руки задаются в чате (двойной клик по руке). */
public class HandsModule extends Module {
    /** dx, dy — сдвиг в долях экрана (вправо / вниз), scale — размер. */
    public static final class Cfg {
        public float dx, dy, scale = 1f;
    }

    public static final Cfg MAIN = new Cfg(), OFF = new Cfg();
    private static HandsModule instance;

    public HandsModule() {
        super("Hands", Category.VISUALS);
        super.setEnabled(true);
        instance = this;
    }

    public static boolean active() { return instance != null && instance.isEnabled(); }

    /** Вызывается из миксина перед отрисовкой руки/предмета от первого лица. */
    public static void apply(AbstractClientPlayerEntity player, Hand hand, MatrixStack m) {
        if (!active()) return;
        Cfg c = hand == Hand.MAIN_HAND ? MAIN : OFF;
        if (c.dx == 0f && c.dy == 0f && c.scale == 1f) return;
        boolean right = (hand == Hand.MAIN_HAND) == (player.getMainArm() == Arm.RIGHT);
        float side = right ? 1f : -1f;
        m.translate(c.dx * 1.8f, -c.dy, 0f);
        float ax = side * 0.56f, ay = -0.5f, az = -0.72f;     // примерная точка, где рука обычно «держится»
        m.translate(ax, ay, az);
        m.scale(c.scale, c.scale, c.scale);
        m.translate(-ax, -ay, -az);
    }

    private static float f(Properties p, String key, float def) {
        try { String v = p.getProperty(key); return v == null ? def : Float.parseFloat(v); } catch (Exception e) { return def; }
    }

    @Override public void loadExtra(Properties p, String k) {
        MAIN.dx = f(p, k + ".main.dx", 0f); MAIN.dy = f(p, k + ".main.dy", 0f); MAIN.scale = f(p, k + ".main.scale", 1f);
        OFF.dx = f(p, k + ".off.dx", 0f); OFF.dy = f(p, k + ".off.dy", 0f); OFF.scale = f(p, k + ".off.scale", 1f);
    }

    @Override public void saveExtra(Properties p, String k) {
        p.setProperty(k + ".main.dx", String.valueOf(MAIN.dx)); p.setProperty(k + ".main.dy", String.valueOf(MAIN.dy));
        p.setProperty(k + ".main.scale", String.valueOf(MAIN.scale));
        p.setProperty(k + ".off.dx", String.valueOf(OFF.dx)); p.setProperty(k + ".off.dy", String.valueOf(OFF.dy));
        p.setProperty(k + ".off.scale", String.valueOf(OFF.scale));
    }
}
