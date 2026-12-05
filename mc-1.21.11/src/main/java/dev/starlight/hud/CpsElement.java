package dev.starlight.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;

public class CpsElement extends HudModule {
    private final Deque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private boolean lDown, rDown;

    public CpsElement() { super("CPS", 0.01f, 0.17f, true); }

    private void poll(MinecraftClient mc) {
        long win = mc.getWindow().getHandle(), now = System.currentTimeMillis();
        boolean l = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        if (mc.currentScreen == null) {
            if (l && !lDown) left.add(now);
            if (r && !rDown) right.add(now);
        }
        lDown = l;
        rDown = r;
        while (!left.isEmpty() && now - left.peekFirst() > 1000) left.pollFirst();
        while (!right.isEmpty() && now - right.peekFirst() > 1000) right.pollFirst();
    }

    private String text() { return "CPS  " + left.size() + " | " + right.size(); }

    @Override public int width(MinecraftClient mc, boolean editing) { poll(mc); return 16 + textW(mc, text()); }

    @Override public int height(MinecraftClient mc, boolean editing) { return 18; }

    @Override public void draw(MinecraftClient mc, DrawContext ctx, boolean editing) {
        plate(ctx, 16 + textW(mc, text()), 18);
        ctx.drawTextWithShadow(mc.textRenderer, text(), 8, 5, 0xFFFFFFFF);
    }
}
