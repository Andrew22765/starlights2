package dev.starlight.render;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class Draw {
    public static final Identifier RING = Identifier.of("starlight", "textures/effect/ring.png");
    public static final Identifier STAR = Identifier.of("starlight", "textures/effect/star.png");

    private Draw() {}

    /** Квадрат, всегда повёрнутый к камере (звёзды). */
    public static void billboard(WorldRenderContext ctx, Identifier tex, Vec3d pos,
                                 float size, float spin, int argb) {
        MatrixStack m = ctx.matrixStack();
        Vec3d cam = ctx.camera().getPos();
        m.push();
        m.translate(pos.x - cam.x, pos.y - cam.y, pos.z - cam.z);
        m.multiply(new Quaternionf(ctx.camera().getRotation()));
        m.multiply(RotationAxis.POSITIVE_Z.rotation(spin));
        quad(ctx, m, tex, size, argb);
        m.pop();
    }

    /** Горизонтальный квадрат (кольцо вокруг цели). */
    public static void flat(WorldRenderContext ctx, Identifier tex, Vec3d pos,
                            float size, float spin, int argb) {
        MatrixStack m = ctx.matrixStack();
        Vec3d cam = ctx.camera().getPos();
        m.push();
        m.translate(pos.x - cam.x, pos.y - cam.y, pos.z - cam.z);
        m.multiply(RotationAxis.POSITIVE_Y.rotation(spin));
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
        quad(ctx, m, tex, size, argb);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180)); // обратная сторона
        quad(ctx, m, tex, size, argb);
        m.pop();
    }

    private static void quad(WorldRenderContext ctx, MatrixStack m, Identifier tex, float s, int argb) {
        VertexConsumer vc = ctx.consumers().getBuffer(RenderLayer.getEntityTranslucentEmissive(tex));
        Matrix4f mat = m.peek().getPositionMatrix();
        int a = argb >>> 24, r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        int light = 0xF000F0;
        vc.vertex(mat, -s, -s, 0).color(r, g, b, a).texture(0, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(0, 0, 1);
        vc.vertex(mat,  s, -s, 0).color(r, g, b, a).texture(1, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(0, 0, 1);
        vc.vertex(mat,  s,  s, 0).color(r, g, b, a).texture(1, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(0, 0, 1);
        vc.vertex(mat, -s,  s, 0).color(r, g, b, a).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(0, 0, 1);
    }
}
