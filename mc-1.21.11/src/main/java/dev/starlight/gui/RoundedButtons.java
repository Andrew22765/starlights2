package dev.starlight.gui;

import dev.starlight.module.impl.RoundedUiModule;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Скруглённые кнопки Minecraft на любом экране (настройки, пауза, выбор мира…).
 * Оригинальная кнопка делается прозрачной (клики и подсказки работают как раньше),
 * а поверх рисуется такая же, но со скруглёнными углами. Выключил «Rounded UI» — всё как в ванили.
 */
public final class RoundedButtons {
    private static final Set<ClickableWidget> HIDDEN = Collections.newSetFromMap(new WeakHashMap<>());

    private RoundedButtons() {}

    private static boolean eligible(ClickableWidget w) {
        return w instanceof ButtonWidget || w instanceof CyclingButtonWidget<?>;
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof StarlightTitleScreen || screen instanceof ClickGui || screen instanceof FriendsScreen) return;
            ScreenEvents.beforeRender(screen).register((s, ctx, mx, my, delta) -> sync(s));
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> {
                if (!RoundedUiModule.active()) return;
                MinecraftClient mc = MinecraftClient.getInstance();
                for (ClickableWidget w : Screens.getButtons(s)) {
                    if (!HIDDEN.contains(w) || !w.visible) continue;
                    boolean hover = w.isHovered() || w.isFocused();
                    Ui.mcButton(ctx, w.getX(), w.getY(), w.getWidth(), w.getHeight(), RoundedUiModule.radius(), hover, w.active);
                    ctx.drawCenteredTextWithShadow(mc.textRenderer, w.getMessage(), w.getX() + w.getWidth() / 2,
                        w.getY() + (w.getHeight() - 8) / 2, w.active ? 0xFFFFFFFF : 0xFFA0A0A0);
                }
            });
        });
    }

    private static void sync(Screen s) {
        boolean on = RoundedUiModule.active();
        for (ClickableWidget w : Screens.getButtons(s)) {
            if (!eligible(w)) continue;
            if (on) {
                HIDDEN.add(w);
                w.setAlpha(0f);
            } else if (HIDDEN.remove(w)) {
                w.setAlpha(1f);
            }
        }
    }
}
