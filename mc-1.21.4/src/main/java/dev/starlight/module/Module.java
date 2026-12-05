package dev.starlight.module;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;

public abstract class Module {
    public final String name;
    public final Category category;
    private boolean enabled;

    protected Module(String name, Category category) {
        this.name = name;
        this.category = category;
    }

    public boolean isEnabled() { return enabled; }
    public void toggle() { enabled = !enabled; ModuleConfig.save(); }
    public void setEnabled(boolean v) { enabled = v; ModuleConfig.save(); }
    /** Без сохранения в конфиг (при загрузке). */
    public void setEnabledQuiet(boolean v) { enabled = v; }

    /** Необязательная числовая настройка (например, радиус скругления). */
    public boolean hasValue() { return false; }
    public int value() { return 0; }
    public int minValue() { return 0; }
    public int maxValue() { return 0; }
    public void stepValue(int dir) {}
    public void setValue(int v) {}
    /** Дополнительные данные функции для конфига. */
    public void loadExtra(java.util.Properties p, String key) {}
    public void saveExtra(java.util.Properties p, String key) {}
    /** Как значение показывается в ClickGUI. */
    public String valueLabel() { return String.valueOf(value()); }

    /** Рисование на экране игры (HUD). */
    public void onHud(MinecraftClient mc, DrawContext ctx) {}

    public void onTick(MinecraftClient mc) {}
    public void onAttack(MinecraftClient mc, Entity target) {}
    public void onRender(MinecraftClient mc, WorldRenderContext ctx) {}
}
