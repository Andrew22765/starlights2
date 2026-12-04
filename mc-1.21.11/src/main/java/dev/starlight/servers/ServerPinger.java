package dev.starlight.servers;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Hashtable;

/** Запрос статуса сервера по протоколу Minecraft (Server List Ping): онлайн, версия, описание и пинг. */
public final class ServerPinger {
    private ServerPinger() {}

    public static final class Result {
        public boolean online;
        public int players, max;
        public long pingMs = -1;
        public String motd = "", version = "";
    }

    public static Result ping(String address, int timeoutMs) {
        Result r = new Result();
        String host = address.trim();
        int port = 25565;
        int ci = host.lastIndexOf(':');
        boolean explicit = false;
        if (ci > 0 && host.indexOf(':') == ci) {
            try { port = Integer.parseInt(host.substring(ci + 1)); explicit = true; host = host.substring(0, ci); } catch (NumberFormatException ignored) {}
        }
        String shownHost = host;
        if (!explicit) {
            String[] srv = srv(host);
            if (srv != null) { host = srv[0]; port = Integer.parseInt(srv[1]); }
        }
        try (Socket s = new Socket()) {
            long c0 = System.nanoTime();
            s.connect(new InetSocketAddress(host, port), timeoutMs);
            long connectMs = (System.nanoTime() - c0) / 1_000_000;
            s.setSoTimeout(timeoutMs);
            DataOutputStream out = new DataOutputStream(s.getOutputStream());
            DataInputStream in = new DataInputStream(s.getInputStream());

            ByteArrayOutputStream hb = new ByteArrayOutputStream();
            DataOutputStream h = new DataOutputStream(hb);
            writeVarInt(h, 0x00);
            writeVarInt(h, 765);                     // версия протокола: сервер всё равно ответит статусом
            writeString(h, shownHost);
            h.writeShort(port);
            writeVarInt(h, 1);                       // следующее состояние: status
            writePacket(out, hb.toByteArray());
            writePacket(out, new byte[] {0x00});     // запрос статуса
            out.flush();

            readVarInt(in);                          // длина пакета
            if (readVarInt(in) != 0x00) throw new IOException("unexpected packet");
            int jlen = readVarInt(in);
            if (jlen <= 0 || jlen > (1 << 22)) throw new IOException("bad length");
            byte[] data = new byte[jlen];
            in.readFully(data);
            parse(new String(data, StandardCharsets.UTF_8), r);
            r.online = true;
            r.pingMs = connectMs;

            try {                                     // настоящий пинг: пакет ping → pong
                ByteArrayOutputStream pb = new ByteArrayOutputStream();
                DataOutputStream p = new DataOutputStream(pb);
                writeVarInt(p, 0x01);
                long t0 = System.nanoTime();
                p.writeLong(t0);
                writePacket(out, pb.toByteArray());
                out.flush();
                readVarInt(in);
                readVarInt(in);
                in.readLong();
                r.pingMs = (System.nanoTime() - t0) / 1_000_000;
            } catch (IOException ignored) {}          // не все серверы отвечают — оставим время соединения
        } catch (Exception e) {
            r.online = false;
        }
        return r;
    }

    private static void parse(String json, Result r) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        if (o.has("players") && o.get("players").isJsonObject()) {
            JsonObject pl = o.getAsJsonObject("players");
            r.players = pl.has("online") ? pl.get("online").getAsInt() : 0;
            r.max = pl.has("max") ? pl.get("max").getAsInt() : 0;
        }
        if (o.has("version") && o.get("version").isJsonObject() && o.getAsJsonObject("version").has("name"))
            r.version = clean(o.getAsJsonObject("version").get("name").getAsString());
        if (o.has("description")) r.motd = clean(flatten(o.get("description")).replaceAll("\\s+", " ").trim());
    }

    private static String flatten(JsonElement e) {
        if (e == null || e.isJsonNull()) return "";
        if (e.isJsonPrimitive()) return e.getAsString();
        if (e.isJsonArray()) {
            StringBuilder sb = new StringBuilder();
            for (JsonElement x : (JsonArray) e) sb.append(flatten(x));
            return sb.toString();
        }
        JsonObject o = e.getAsJsonObject();
        StringBuilder sb = new StringBuilder();
        if (o.has("text")) sb.append(o.get("text").getAsString());
        if (o.has("extra")) sb.append(flatten(o.get("extra")));
        return sb.toString();
    }

    private static String clean(String s) { return s.replaceAll("\u00a7.", ""); }

    private static String[] srv(String host) {
        try {
            Hashtable<String, String> env = new Hashtable<>();
            env.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
            env.put("java.naming.provider.url", "dns:");
            env.put("com.sun.jndi.dns.timeout.initial", "2000");
            env.put("com.sun.jndi.dns.timeout.retries", "1");
            DirContext ctx = new InitialDirContext(env);
            Attributes a = ctx.getAttributes("_minecraft._tcp." + host, new String[] {"SRV"});
            Attribute at = a.get("srv");
            if (at != null && at.size() > 0) {
                String[] p = at.get(0).toString().split(" ");
                String target = p[3];
                if (target.endsWith(".")) target = target.substring(0, target.length() - 1);
                return new String[] {target, p[2]};
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static void writePacket(DataOutputStream out, byte[] payload) throws IOException {
        writeVarInt(out, payload.length);
        out.write(payload);
    }

    private static void writeString(DataOutputStream out, String s) throws IOException {
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        writeVarInt(out, b.length);
        out.write(b);
    }

    private static void writeVarInt(DataOutputStream out, int v) throws IOException {
        while ((v & ~0x7F) != 0) { out.writeByte((v & 0x7F) | 0x80); v >>>= 7; }
        out.writeByte(v);
    }

    private static int readVarInt(DataInputStream in) throws IOException {
        int num = 0, shift = 0;
        while (true) {
            int b = in.readUnsignedByte();
            num |= (b & 0x7F) << shift;
            if ((b & 0x80) == 0) return num;
            shift += 7;
            if (shift > 35) throw new IOException("VarInt too big");
        }
    }
}
