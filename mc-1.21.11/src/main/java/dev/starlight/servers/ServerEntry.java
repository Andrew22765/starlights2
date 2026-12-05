package dev.starlight.servers;

/** Один сервер каталога; поля обновляются из фоновых потоков. */
public final class ServerEntry {
    public static final int LOADING = 0, ONLINE = 1, OFFLINE = 2;

    public final String name, address;
    public volatile int state = LOADING;
    public volatile int players, max;
    public volatile long ping = -1;
    public volatile String motd = "", version = "";

    public ServerEntry(String name, String address) {
        this.name = name;
        this.address = address;
    }
}
