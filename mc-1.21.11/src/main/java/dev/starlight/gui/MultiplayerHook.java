package dev.starlight.gui;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import org.lwjgl.glfw.GLFW;

/** Добавляет кнопку «Каталог серверов» на экран «Многопользовательская игра». */
public final class MultiplayerHook {
    private static boolean wasDown;

    private MultiplayerHook() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof MultiplayerScreen)) return;
            wasDown = false;
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> {
                MinecraftClient mc = MinecraftClient.getInstance();
                int sw = mc.getWindow().getScaledWidth();
                int bw = 132, bh = 18, bx = sw - bw - 8, by = 6;
                boolean hover = mx >= bx && mx < bx + bw && my >= by && my < by + bh;
                Ui.pill(ctx, bx, by, bw, bh, hover ? 1f : 0f);
                ctx.drawCenteredTextWithShadow(mc.textRenderer, "Каталог серверов", bx + bw / 2, by + 5, 0xFFFFFFFF);
                boolean down = GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
                if (down && !wasDown && hover) mc.setScreen(new ServerCatalogScreen(s));
                wasDown = down;
            });
        });
    }
}
