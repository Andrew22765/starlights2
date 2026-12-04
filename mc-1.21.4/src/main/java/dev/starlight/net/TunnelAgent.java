package dev.starlight.net;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;

/** Клиент туннеля: держит соединение с relay и пробрасывает подключения друзей в локальный мир. */
public final class TunnelAgent {
    public interface Listener {
        void onReady(String publicAddress);
        void onError(String message);
        void onClosed();
    }

    private final String relayHost;
    private final int relayPort;
    private final String token;
    private final int localPort;
    private volatile boolean running;
    private volatile Socket control;

    public TunnelAgent(String relayHost, int relayPort, String token, int localPort) {
        this.relayHost = relayHost;
        this.relayPort = relayPort;
        this.token = token;
        this.localPort = localPort;
    }

    public boolean isRunning() { return running; }

    public void start(Listener l) {
        running = true;
        Thread t = new Thread(() -> run(l), "starlight-tunnel");
        t.setDaemon(true);
        t.start();
    }

    public void stop() {
        running = false;
        close(control);
    }

    private void run(Listener l) {
        try (Socket c = new Socket()) {
            control = c;
            c.connect(new InetSocketAddress(relayHost, relayPort), 5000);
            c.setKeepAlive(true);
            OutputStream out = c.getOutputStream();
            out.write(("HOST " + token + "\n").getBytes("UTF-8"));
            out.flush();
            BufferedReader in = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
            String line = in.readLine();
            if (line == null) { l.onError("relay закрыл соединение"); return; }
            if (!line.startsWith("OK ")) { l.onError(line.startsWith("ERR ") ? line.substring(4) : line); return; }
            l.onReady(relayHost + ":" + line.substring(3).trim());
            while (running && (line = in.readLine()) != null) {
                if (line.startsWith("CONN ")) {
                    String id = line.substring(5).trim();
                    Thread th = new Thread(() -> bridge(id), "starlight-bridge-" + id);
                    th.setDaemon(true);
                    th.start();
                }
            }
        } catch (IOException e) {
            if (running) l.onError("нет связи с relay: " + e.getMessage());
        } finally {
            running = false;
            l.onClosed();
        }
    }

    /** Один друг = одно сквозное соединение: relay <-> локальный мир. */
    private void bridge(String id) {
        Socket local = null, data = null;
        try {
            local = new Socket("127.0.0.1", localPort);
            local.setTcpNoDelay(true);
            data = new Socket();
            data.connect(new InetSocketAddress(relayHost, relayPort), 5000);
            data.setTcpNoDelay(true);
            data.getOutputStream().write(("DATA " + id + "\n").getBytes("UTF-8"));
            data.getOutputStream().flush();
            final Socket a = local, b = data;
            Thread up = new Thread(() -> pump(a, b), "starlight-up-" + id);
            up.setDaemon(true);
            up.start();
            pump(b, a);
        } catch (IOException e) {
            close(local);
            close(data);
        }
    }

    private static void pump(Socket from, Socket to) {
        byte[] buf = new byte[16384];
        try {
            InputStream in = from.getInputStream();
            OutputStream out = to.getOutputStream();
            int n;
            while ((n = in.read(buf)) >= 0) { out.write(buf, 0, n); out.flush(); }
        } catch (IOException ignored) {
        } finally {
            close(from);
            close(to);
        }
    }

    private static void close(Socket s) { try { if (s != null) s.close(); } catch (IOException ignored) {} }
}
