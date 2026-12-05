package dev.starlight.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;

public class FpsPingElement extends HudModule {
    public FpsPingElement() { super("FPS & Ping", 0.01f, 0.01f, true); }

    private static int fpsColor(int fps) { return fps >= 60 ? 0xFF7CFC8A : fps >= 30 ? 0xFFFFD166 : 0xFFFF6B6B; }
    private static int pingColor(int ms) { return ms < 60 ? 0xFF7CFC8A : ms < 150 ? 0xFFFFD166 : 0xFFFF6B6B; }

    private String ping(MinecraftClient mc) {
        ClientPlayNetworkHandler nh = mc.getNetworkHandler();
        PlayerListEntry e = (nh == null || mc.player == null) ? null : nh.getPlayerListEntry(mc.player.getUuid());
        return (mc.isInSingleplayer() || e == null) ? "-" : e.getLatency() + " ms";
    }

    @Override public int width(MinecraftClient mc, boolean editing) {
        return 16 + textW(mc, "FPS " + mc.getCurrentFps() + "   Ping " + ping(mc));
    }

    @Override public int height(MinecraftClient mc, boolean editing) { return 18; }

    @Override public void draw(MinecraftClient mc, DrawContext ctx, boolean editing) {
        plate(ctx, width(mc, editing), 18);
        String fps = String.valueOf(mc.getCurrentFps()), ping = ping(mc);
        int ms = 0;
        try { ms = ping.endsWith("ms") ? Integer.parseInt(ping.replace(" ms", "")) : 0; } catch (NumberFormatException ignored) {}
        int pc = ping.equals("-") ? 0xFFBBBBDD : pingColor(ms);
        int x = 8, y = 5;
        ctx.drawTextWithShadow(mc.textRenderer, "FPS ", x, y, 0xFFBBBBDD);
        x += textW(mc, "FPS ");
        ctx.drawTextWithShadow(mc.textRenderer, fps, x, y, fpsColor(mc.getCurrentFps()));
        x += textW(mc, fps);
        ctx.drawTextWithShadow(mc.textRenderer, "   Ping ", x, y, 0xFFBBBBDD);
        x += textW(mc, "   Ping ");
        ctx.drawTextWithShadow(mc.textRenderer, ping, x, y, pc);
    }
}
