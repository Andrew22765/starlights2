package dev.starlight.gui;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/** Фоны главного меню: папка .minecraft/config/starlight/backgrounds (png/jpg). */
public final class Backgrounds {
    public static final Identifier TEX = Identifier.of("starlight", "dynamic/background");
    private static final Path ROOT = FabricLoader.getInstance().getConfigDir().resolve("starlight");
    public static final Path DIR = ROOT.resolve("backgrounds");
    private static final Path SELECTED = ROOT.resolve("selected.txt");

    private static List<Path> files = new ArrayList<>();
    private static int index = 0;
    private static boolean registered;
    public static int texW, texH;

    private Backgrounds() {}

    /** Вызывать при открытии меню: создаёт папку, кладёт стандартный фон, читает список. */
    public static void init() {
        try {
            Files.createDirectories(DIR);
            Path def = DIR.resolve("default.png");
            if (!Files.exists(def)) {
                try (InputStream in = Backgrounds.class.getResourceAsStream("/assets/starlight/default_background.png")) {
                    if (in != null) Files.copy(in, def);
                }
            }
            refresh();
            if (Files.exists(SELECTED)) {
                String name = Files.readString(SELECTED).trim();
                for (int i = 0; i < files.size(); i++)
                    if (files.get(i).getFileName().toString().equals(name)) index = i;
            }
            apply();
        } catch (IOException e) { e.printStackTrace(); }
    }

    public static void refresh() throws IOException {
        try (Stream<Path> s = Files.list(DIR)) {
            files = s.filter(p -> {
                String n = p.getFileName().toString().toLowerCase();
                return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg");
            }).sorted().toList();
        }
        if (index >= files.size()) index = 0;
    }

    public static boolean hasImage() { return registered; }
    public static int count() { return files.size(); }

    public static void next() {
        if (files.isEmpty()) return;
        index = (index + 1) % files.size();
        apply();
    }

    /** Копирует картинку в папку фонов и выбирает её. */
    public static void addAndSelect(Path src) {
        try {
            Files.createDirectories(DIR);
            Path dst = DIR.resolve(src.getFileName().toString());
            if (!src.toAbsolutePath().equals(dst.toAbsolutePath()))
                Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
            refresh();
            for (int i = 0; i < files.size(); i++)
                if (files.get(i).getFileName().equals(dst.getFileName())) index = i;
            apply();
        } catch (IOException e) { e.printStackTrace(); }
    }

    private static void apply() {
        if (files.isEmpty()) return;
        Path p = files.get(index);
        try {
            BufferedImage bi = ImageIO.read(p.toFile());          // читает и jpg, и png
            if (bi == null) return;
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(bi, "png", out);                          // NativeImage умеет только png
            NativeImage ni = NativeImage.read(new ByteArrayInputStream(out.toByteArray()));

            MinecraftClient mc = MinecraftClient.getInstance();
            if (registered) mc.getTextureManager().destroyTexture(TEX);
            mc.getTextureManager().registerTexture(TEX, new NativeImageBackedTexture(() -> "starlight_background", ni));
            texW = ni.getWidth();
            texH = ni.getHeight();
            registered = true;
            Files.createDirectories(ROOT);
            Files.writeString(SELECTED, p.getFileName().toString());
        } catch (Exception e) { e.printStackTrace(); }
    }
}
