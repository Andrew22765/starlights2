package dev.starlight.module.impl;

import dev.starlight.module.Category;
import dev.starlight.module.Module;

/** Цвет оформления (акцент): значение 0..8 выбирает цвет из палитры. */
public class AccentModule extends Module {
    private static final String[] NAMES = {"Violet", "Blue", "Cyan", "Green", "Yellow", "Orange", "Pink", "Red", "White"};
    private static final int[] COLORS = {0xC4B5FD, 0x93C5FD, 0x67E8F9, 0x86EFAC, 0xFDE68A, 0xFDBA74, 0xF9A8D4, 0xFCA5A5, 0xFFFFFF};
    private static AccentModule instance;
    private int index;

    public AccentModule() {
        super("Accent Color", Category.VISUALS);
        super.setEnabled(true);
        instance = this;
    }

    @Override public boolean hasValue() { return true; }
    @Override public int value() { return index; }
    @Override public int minValue() { return 0; }
    @Override public int maxValue() { return COLORS.length - 1; }
    @Override public void setValue(int v) { index = Math.max(0, Math.min(COLORS.length - 1, v)); }
    @Override public void stepValue(int dir) { index = Math.floorMod(index + dir, COLORS.length); }
    @Override public String valueLabel() { return NAMES[index]; }

    /** Цвет оформления (RGB). */
    public static int accent() {
        return instance == null || !instance.isEnabled() ? COLORS[0] : COLORS[instance.index];
    }
}
