package dev.starlight.friends;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Список друзей: config/starlight/friends.txt, строки вида  ник|адрес  (адрес необязателен). */
public final class FriendManager {
    public record Friend(String name, String address) {}

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("starlight/friends.txt");
    private static final Map<String, Friend> FRIENDS = new LinkedHashMap<>();
    private static boolean loaded;

    private FriendManager() {}

    private static void load() {
        if (loaded) return;
        loaded = true;
        try {
            if (!Files.exists(FILE)) return;
            for (String line : Files.readAllLines(FILE, StandardCharsets.UTF_8)) {
                if (line.isBlank()) continue;
                String[] p = line.split("\\|", 2);
                FRIENDS.put(p[0].toLowerCase(), new Friend(p[0], p.length > 1 ? p[1] : ""));
            }
        } catch (IOException e) { e.printStackTrace(); }
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            List<String> lines = new ArrayList<>();
            for (Friend f : FRIENDS.values()) lines.add(f.name() + "|" + f.address());
            Files.write(FILE, lines, StandardCharsets.UTF_8);
        } catch (IOException e) { e.printStackTrace(); }
    }

    public static boolean add(String name, String address) {
        load();
        boolean isNew = !FRIENDS.containsKey(name.toLowerCase());
        FRIENDS.put(name.toLowerCase(), new Friend(name, address == null ? "" : address));
        save();
        return isNew;
    }

    public static boolean remove(String name) {
        load();
        boolean had = FRIENDS.remove(name.toLowerCase()) != null;
        if (had) save();
        return had;
    }

    public static Friend get(String name) { load(); return FRIENDS.get(name.toLowerCase()); }
    public static boolean isFriend(String name) { return get(name) != null; }
    public static List<Friend> all() { load(); return List.copyOf(FRIENDS.values()); }
}
