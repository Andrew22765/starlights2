package dev.starlight;

import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;

/** config/starlight/config.properties: адрес relay и токен. */
public final class Settings {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("starlight/config.properties");
    private static final Properties P = new Properties();
    private static boolean loaded;

    private Settings() {}

    private static void load() {
        if (loaded) return;
        loaded = true;
        try (Reader r = Files.newBufferedReader(FILE)) { P.load(r); } catch (IOException ignored) {}
    }

    public static String get(String key) { load(); return P.getProperty(key, "").trim(); }

    public static void set(String key, String value) {
        load();
        P.setProperty(key, value);
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer w = Files.newBufferedWriter(FILE)) { P.store(w, "Starlight"); }
        } catch (IOException e) { e.printStackTrace(); }
    }
}
