package dev.starlight;

import dev.starlight.gui.ClickGui;
import dev.starlight.gui.StarlightTitleScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import dev.starlight.module.*;
import dev.starlight.module.Module;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

public class StarlightClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        dev.starlight.command.StarlightCommands.register();
        dev.starlight.gui.RoundedButtons.register();
        dev.starlight.hud.HudEditor.register();
        dev.starlight.hud.HandsEditor.register();
        dev.starlight.gui.MultiplayerHook.register();
        dev.starlight.module.ModuleConfig.load();
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((ctx, tickCounter) -> hud(ctx));
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.starlight.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.starlight"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.currentScreen instanceof TitleScreen) mc.setScreen(new StarlightTitleScreen());
            while (open.wasPressed()) mc.setScreen(new ClickGui());
            for (Module m : ModuleManager.MODULES) if (m.isEnabled()) m.onTick(mc);
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient) {
                MinecraftClient mc = MinecraftClient.getInstance();
                for (Module m : ModuleManager.MODULES) if (m.isEnabled()) m.onAttack(mc, entity);
            }
            return ActionResult.PASS;
        });

        WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            for (Module m : ModuleManager.MODULES) if (m.isEnabled()) m.onRender(mc, ctx);
        });
    }

    private static void hud(net.minecraft.client.gui.DrawContext ctx) {
        dev.starlight.hud.HudManager.render(MinecraftClient.getInstance(), ctx);
    }
}
