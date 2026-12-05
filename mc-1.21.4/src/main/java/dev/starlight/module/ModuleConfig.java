package dev.starlight.module;

import dev.starlight.hud.HudModule;
import net.fabricmc.loader.api.FabricLoader;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Запоминает включённые функции, значения и положение плашек: .minecraft/config/starlight/modules.properties */
public final class ModuleConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("starlight").resolve("modules.properties");
    private static boolean ready;

    private ModuleConfig() {}

    private static String key(Module m) { return m.name.toLowerCase().replaceAll("[^a-z0-9]+", "_"); }

    public static void load() {
        Properties p = new Properties();
        try {
            if (Files.exists(FILE)) try (var in = Files.newInputStream(FILE)) { p.load(in); }
        } catch (Exception ignored) {}
        for (Module m : ModuleManager.MODULES) {
            String k = key(m);
            try {
                String on = p.getProperty(k + ".on");
                if (on != null) m.setEnabledQuiet(Boolean.parseBoolean(on));
                if (m.hasValue()) {
                    String v = p.getProperty(k + ".value");
                    if (v != null) m.setValue(Integer.parseInt(v.trim()));
                }
                m.loadExtra(p, k);
                if (m instanceof HudModule h) {
                    String x = p.getProperty(k + ".px"), y = p.getProperty(k + ".py"), s = p.getProperty(k + ".scale");
                    if (x != null) h.px = Float.parseFloat(x);
                    if (y != null) h.py = Float.parseFloat(y);
                    if (s != null) h.scale = Math.max(0.5f, Math.min(3f, Float.parseFloat(s)));
                }
            } catch (Exception ignored) {}
        }
        ready = true;
    }

    public static void save() {
        if (!ready) return;
        Properties p = new Properties();
        for (Module m : ModuleManager.MODULES) {
            String k = key(m);
            p.setProperty(k + ".on", String.valueOf(m.isEnabled()));
            if (m.hasValue()) p.setProperty(k + ".value", String.valueOf(m.value()));
            m.saveExtra(p, k);
            if (m instanceof HudModule h) {
                p.setProperty(k + ".px", String.valueOf(h.px));
                p.setProperty(k + ".py", String.valueOf(h.py));
                p.setProperty(k + ".scale", String.valueOf(h.scale));
            }
        }
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream out = Files.newOutputStream(FILE)) { p.store(out, "Starlight modules"); }
        } catch (Exception ignored) {}
    }
}
