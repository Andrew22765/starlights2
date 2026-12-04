package dev.starlight.gui;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Имя на экране блокировки: задаётся игроком и запоминается в .minecraft/config/starlight/name.txt. */
public final class ProfileName {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("starlight").resolve("name.txt");
    private static String cached;

    private ProfileName() {}

    /** Сохранённое имя или fallback (ник из игры), если своё не задано. */
    public static String get(String fallback) {
        if (cached == null) {
            cached = "";
            try {
                if (Files.exists(FILE)) cached = Files.readString(FILE).trim();
            } catch (Exception ignored) {}
        }
        return cached.isEmpty() ? fallback : cached;
    }

    /** Пустая строка = вернуть ник из игры. */
    public static void set(String name) {
        cached = name.trim();
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, cached);
        } catch (Exception ignored) {}
    }
}
