package dev.starlight.servers;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Каталог популярных серверов + ваши строки из config/starlight/servers.txt («Название | адрес»). */
public final class ServerCatalog {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("starlight").resolve("servers.txt");
    private static final ExecutorService POOL = Executors.newFixedThreadPool(6, r -> {
        Thread t = new Thread(r, "Starlight-ServerPing");
        t.setDaemon(true);
        return t;
    });

    private static final String[][] DEFAULTS = {
        {"Hypixel", "mc.hypixel.net"},
        {"2b2t", "2b2t.org"},
        {"Wynncraft", "play.wynncraft.com"},
        {"CubeCraft", "play.cubecraft.net"},
        {"Complex Gaming", "hub.mc-complex.com"},
        {"Manacube", "play.manacube.com"},
        {"Minehut", "minehut.com"}
    };

    private ServerCatalog() {}

    public static List<ServerEntry> load() {
        List<ServerEntry> out = new ArrayList<>();
        for (String[] d : DEFAULTS) out.add(new ServerEntry(d[0], d[1]));
        try {
            if (!Files.exists(FILE)) {
                Files.createDirectories(FILE.getParent());
                Files.writeString(FILE, "# Свои серверы для каталога, по одному в строке: Название | адрес\n# Пример: Мой сервер | play.example.com:25565\n");
            } else {
                for (String line : Files.readAllLines(FILE)) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    String[] p = line.split("\\|", 2);
                    String addr = p.length == 2 ? p[1].trim() : p[0].trim();
                    String name = p.length == 2 ? p[0].trim() : addr;
                    if (!addr.isEmpty() && out.stream().noneMatch(e -> e.address.equalsIgnoreCase(addr))) out.add(new ServerEntry(name, addr));
                }
            }
        } catch (Exception ignored) {}
        return out;
    }

    public static void refresh(ServerEntry e) {
        e.state = ServerEntry.LOADING;
        POOL.submit(() -> {
            ServerPinger.Result r = ServerPinger.ping(e.address, 4000);
            e.players = r.players;
            e.max = r.max;
            e.ping = r.pingMs;
            e.motd = r.motd;
            e.version = r.version;
            e.state = r.online ? ServerEntry.ONLINE : ServerEntry.OFFLINE;
        });
    }

    public static void refreshAll(List<ServerEntry> list) { for (ServerEntry e : list) refresh(e); }
}
