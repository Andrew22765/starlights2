package dev.starlight.mixin;

import dev.starlight.module.impl.HandsModule;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    /** Сдвигает и масштабирует руку/предмет от первого лица по настройкам функции Hands. */
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void starlight$hands(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                                 float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                                 net.minecraft.client.render.command.OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        HandsModule.apply(player, hand, matrices);
    }
}
