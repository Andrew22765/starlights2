package dev.starlight.hud;

import dev.starlight.gui.Icons;
import dev.starlight.gui.ProfileName;
import dev.starlight.gui.Ui;
import dev.starlight.module.impl.AccentModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Общая плашка: значок, имя, FPS, пинг и время. Имя берётся то же, что вы задали на главном экране. */
public class InfoBarElement extends HudModule {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int H = 18, ICON = 11, GAP = 9;

    public InfoBarElement() { super("Info Bar", 0.30f, 0.01f, true); }

    private String name(MinecraftClient mc) { return ProfileName.get(mc.getSession().getUsername()); }

    private String fps(MinecraftClient mc) { return mc.getCurrentFps() + " FPS"; }

    private String ping(MinecraftClient mc) {
        ClientPlayNetworkHandler nh = mc.getNetworkHandler();
        PlayerListEntry e = (nh == null || mc.player == null) ? null : nh.getPlayerListEntry(mc.player.getUuid());
        return (mc.isInSingleplayer() || e == null ? 0 : e.getLatency()) + " ms";
    }

    @Override public int width(MinecraftClient mc, boolean editing) {
        String t = LocalTime.now().format(TIME);
        return 8 + 11 + 7 + 3 * 0
            + (ICON + 3 + textW(mc, name(mc))) + GAP
            + (ICON + 3 + textW(mc, fps(mc))) + GAP
            + (ICON + 3 + textW(mc, ping(mc))) + GAP
            + (ICON + 3 + textW(mc, t)) + 8;
    }

    @Override public int height(MinecraftClient mc, boolean editing) { return H; }

    @Override public void draw(MinecraftClient mc, DrawContext ctx, boolean editing) {
        int w = width(mc, editing);
        Ui.panel(ctx, 0, 0, w, H, H / 2, 0x99101028, 0x99181838, 0x55FFFFFF);
        int iconCol = 0xCCBBBBDD, textCol = 0xFFF0F0FA, cy = H / 2;
        int x = 8;
        Icons.drawSoft(ctx, "logo", x + 5, cy, ICON, 0xFF000000 | (AccentModule.accent() & 0xFFFFFF));
        x += 11 + 3;
        ctx.fill(x, 4, x + 1, H - 4, 0x55FFFFFF);
        x += 4;
        String[] icons = {"user", "gauge", "wifi", "clock"};
        String[] texts = {name(mc), fps(mc), ping(mc), LocalTime.now().format(TIME)};
        for (int i = 0; i < 4; i++) {
            Icons.drawSoft(ctx, icons[i], x + ICON / 2, cy, ICON, iconCol);
            x += ICON + 3;
            ctx.drawTextWithShadow(mc.textRenderer, texts[i], x, 5, textCol);
            x += textW(mc, texts[i]) + GAP;
        }
    }
}
