package dev.starlight.module.impl;

import dev.starlight.module.Category;
import dev.starlight.module.Module;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Скругление кнопок и панелей: включается/выключается, значение — радиус угла (0..10). Запоминается в config/starlight/rounded.txt. */
public class RoundedUiModule extends Module {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("starlight").resolve("rounded.txt");
    private static RoundedUiModule instance;
    private int amount = 4;

    public RoundedUiModule() {
        super("Rounded UI", Category.VISUALS);
        super.setEnabled(true);
        instance = this;
        try {
            if (Files.exists(FILE)) {
                for (String line : Files.readAllLines(FILE)) {
                    String[] kv = line.trim().split("=", 2);
                    if (kv.length != 2) continue;
                    if (kv[0].equals("on")) super.setEnabled(Boolean.parseBoolean(kv[1]));
                    else if (kv[0].equals("amount")) amount = Math.max(0, Math.min(10, Integer.parseInt(kv[1].trim())));
                }
            }
        } catch (Exception ignored) {}
    }

    private void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.write(FILE, List.of("on=" + isEnabled(), "amount=" + amount));
        } catch (Exception ignored) {}
    }

    @Override public void toggle() { super.toggle(); save(); }
    @Override public void setEnabled(boolean v) { super.setEnabled(v); save(); }

    @Override public boolean hasValue() { return true; }
    @Override public int value() { return amount; }
    @Override public int minValue() { return 0; }
    @Override public int maxValue() { return 10; }
    @Override public void setValue(int v) { amount = Math.max(0, Math.min(10, v)); }
    @Override public void stepValue(int dir) {
        amount = Math.max(0, Math.min(10, amount + dir));
        save();
    }

    /** Скругление включено и больше нуля. */
    public static boolean active() { return instance != null && instance.isEnabled() && instance.amount > 0; }

    /** Радиус угла кнопок в пикселях. */
    public static int radius() { return instance == null ? 4 : instance.amount; }

    /** Масштабирует «базовый» радиус панели мода: выключено = 0 (квадратные), значение 4 = как задумано. */
    public static int scale(int base) {
        if (instance == null) return base;
        return instance.isEnabled() ? Math.round(base * instance.amount / 4f) : 0;
    }
}
