package dev.starlight.command;

import com.mojang.brigadier.context.CommandContext;
import dev.starlight.Settings;
import dev.starlight.friends.FriendManager;
import dev.starlight.net.TunnelAgent;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.text.Text;

import java.io.IOException;
import java.net.ServerSocket;

import static com.mojang.brigadier.arguments.StringArgumentType.getString;
import static com.mojang.brigadier.arguments.StringArgumentType.greedyString;
import static com.mojang.brigadier.arguments.StringArgumentType.word;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

/**
 *  /friend add|remove|list|copy       — список друзей
 *  /starlight relay <хост:порт> <токен> — настройка relay
 *  /starlight host | stop             — открыть мир для друзей без Radmin
 */
public final class StarlightCommands {
    private static TunnelAgent agent;
    private static String publicAddress = "";

    private StarlightCommands() {}

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(literal("friend")
                .then(literal("add").then(argument("name", word())
                    .executes(c -> add(c, ""))
                    .then(argument("address", greedyString()).executes(c -> add(c, getString(c, "address"))))))
                .then(literal("remove").then(argument("name", word()).executes(StarlightCommands::remove)))
                .then(literal("copy").then(argument("name", word()).executes(StarlightCommands::copy)))
                .then(literal("list").executes(StarlightCommands::list)));

            dispatcher.register(literal("starlight")
                .then(literal("relay").then(argument("address", word())
                    .then(argument("token", greedyString()).executes(StarlightCommands::relay))))
                .then(literal("host").executes(StarlightCommands::host))
                .then(literal("stop").executes(StarlightCommands::stop)));
        });
    }

    // ---------- друзья ----------
    private static int add(CommandContext<FabricClientCommandSource> c, String address) {
        String name = getString(c, "name");
        boolean isNew = FriendManager.add(name, address.trim());
        say(c, (isNew ? "Добавлен в друзья: " : "Обновлён друг: ") + name
            + (address.isBlank() ? "" : "  (адрес " + address.trim() + ")"));
        return 1;
    }

    private static int remove(CommandContext<FabricClientCommandSource> c) {
        String name = getString(c, "name");
        say(c, FriendManager.remove(name) ? "Удалён из друзей: " + name : name + " нет в списке друзей");
        return 1;
    }

    private static int copy(CommandContext<FabricClientCommandSource> c) {
        FriendManager.Friend f = FriendManager.get(getString(c, "name"));
        if (f == null) { say(c, "Такого друга нет"); return 0; }
        if (f.address().isBlank()) { say(c, "У " + f.name() + " не сохранён адрес мира"); return 0; }
        c.getSource().getClient().keyboard.setClipboard(f.address());
        say(c, "Адрес мира " + f.name() + " скопирован: " + f.address()
            + ". Вставьте его в «Сетевая игра → Прямое подключение»");
        return 1;
    }

    private static int list(CommandContext<FabricClientCommandSource> c) {
        var all = FriendManager.all();
        if (all.isEmpty()) { say(c, "Друзей пока нет. Добавьте: /friend add <ник> [адрес]"); return 1; }
        say(c, "Друзья (" + all.size() + "):");
        for (var f : all) say(c, " ★ " + f.name() + (f.address().isBlank() ? "" : "  — " + f.address()));
        return 1;
    }

    // ---------- хостинг ----------
    private static int relay(CommandContext<FabricClientCommandSource> c) {
        Settings.set("relay", getString(c, "address"));
        Settings.set("token", getString(c, "token").trim());
        say(c, "Relay сохранён: " + getString(c, "address") + ". Теперь откройте мир и введите /starlight host");
        return 1;
    }

    private static int host(CommandContext<FabricClientCommandSource> c) {
        MinecraftClient mc = c.getSource().getClient();
        IntegratedServer srv = mc.getServer();
        if (srv == null) { say(c, "Сначала зайдите в одиночный мир, затем введите /starlight host"); return 0; }

        String relay = Settings.get("relay"), token = Settings.get("token");
        if (relay.isEmpty() || token.isEmpty()) {
            say(c, "Сначала настройте relay: /starlight relay <хост[:порт]> <токен>");
            return 0;
        }
        if (agent != null && agent.isRunning()) { say(c, "Уже запущено. Адрес для друзей: " + publicAddress); return 1; }

        String host = relay;
        int relayPort = 25570;
        int colon = relay.lastIndexOf(':');
        if (colon > 0) {
            host = relay.substring(0, colon);
            try { relayPort = Integer.parseInt(relay.substring(colon + 1)); }
            catch (NumberFormatException e) { say(c, "Неверный порт в адресе relay"); return 0; }
        }

        int local = srv.getServerPort();
        if (local <= 0) {                                   // мир ещё не открыт для сети
            local = freePort();
            if (local <= 0 || !srv.openToLan(srv.getDefaultGameMode(), false, local)) {
                say(c, "Не удалось открыть мир для сети");
                return 0;
            }
        }

        agent = new TunnelAgent(host, relayPort, token, local);
        agent.start(new TunnelAgent.Listener() {
            @Override public void onReady(String addr) {
                publicAddress = addr;
                mc.execute(() -> mc.keyboard.setClipboard(addr));
                say(mc, "Мир открыт для друзей! Адрес: " + addr + "  (скопирован в буфер обмена)");
                say(mc, "Друзья: «Сетевая игра → Прямое подключение» и вставить адрес.");
            }
            @Override public void onError(String m) { say(mc, "Ошибка: " + m); }
            @Override public void onClosed() { say(mc, "Туннель закрыт."); }
        });
        say(c, "Подключаюсь к relay " + host + ":" + relayPort + "…");
        return 1;
    }

    private static int stop(CommandContext<FabricClientCommandSource> c) {
        if (agent == null || !agent.isRunning()) { say(c, "Туннель не запущен"); return 0; }
        agent.stop();
        return 1;
    }

    private static int freePort() {
        try (ServerSocket s = new ServerSocket(0)) { return s.getLocalPort(); }
        catch (IOException e) { return -1; }
    }

    // ---------- вывод в чат ----------
    private static void say(CommandContext<FabricClientCommandSource> c, String s) { say(c.getSource().getClient(), s); }

    private static void say(MinecraftClient mc, String s) {
        mc.execute(() -> { if (mc.player != null) mc.player.sendMessage(Text.literal("[Starlight] " + s), false); });
    }
}
