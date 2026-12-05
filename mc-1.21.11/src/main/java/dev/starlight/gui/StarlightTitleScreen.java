package dev.starlight.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Главное меню как экран блокировки: клик — часы уезжают вверх, появляются тёмные круглые кнопки. */
public class StarlightTitleScreen extends Screen {
    private record Btn(String label, String icon) {}

    private static final int R = 13, GAP = 9;
    private final List<Btn> buttons = List.of(
        new Btn("Одиночная игра", "person"),
        new Btn("Сетевая игра", "people"),
        new Btn("Настройки", "gear"),
        new Btn("Выход", "power")
    );
    private final float[] hov = new float[4], shov = new float[2];
    private boolean open;
    private boolean editing;
    private String buffer = "";
    private float anim;
    private long lastMs = System.currentTimeMillis();
    private String toast = "";
    private long toastUntil;

    public StarlightTitleScreen() {
        super(Text.literal("Starlight"));
        Backgrounds.init();
    }

    private void run(int i) {
        switch (i) {
            case 0 -> client.setScreen(new SelectWorldScreen(this));
            case 1 -> client.setScreen(new MultiplayerScreen(this));
            case 2 -> client.setScreen(new OptionsScreen(this, client.options));
            case 3 -> client.scheduleStop();
        }
    }

    private int bx(int i) {
        int total = buttons.size() * 2 * R + (buttons.size() - 1) * GAP;
        return (width - total) / 2 + R + i * (2 * R + GAP);
    }

    private int by() { return Math.round(height * 0.54f); }

    private String displayName() { return ProfileName.get(client.getSession().getUsername()); }

    private boolean nameHit(double mx, double my) {
        int w = textRenderer.getWidth(displayName()) / 2 + 10;
        return Math.abs(mx - width / 2.0) <= w && my >= height - 32 && my <= height - 16;
    }

    private static int alpha(int a, float f) {
        return (Math.max(0, Math.min(255, Math.round(a * f))) << 24) | 0xFFFFFF;
    }

    private void bigText(DrawContext ctx, Text t, int cx, int y, float s, int color) {
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(s, s);
        ctx.drawCenteredTextWithShadow(textRenderer, t, Math.round(cx / s), Math.round(y / s), color);
        ctx.getMatrices().popMatrix();
    }

    // ---------- отрисовка ----------
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long nowMs = System.currentTimeMillis();
        float dt = Math.min(0.1f, (nowMs - lastMs) / 1000f);
        lastMs = nowMs;
        anim += ((open ? 1f : 0f) - anim) * Math.min(1f, dt * 8f);

        drawBackground(ctx);

        LocalDateTime now = LocalDateTime.now();
        String time = now.format(DateTimeFormatter.ofPattern("HH:mm"));
        String date = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("ru")));
        date = Character.toUpperCase(date.charAt(0)) + date.substring(1);

        // часы: по центру экрана, после клика уезжают вверх
        int dateY = Math.round(height * (0.36f + (0.11f - 0.36f) * anim));
        ctx.drawCenteredTextWithShadow(textRenderer, date, width / 2, dateY, alpha(0xCC, 1f));
        bigText(ctx, Text.literal(time).formatted(Formatting.BOLD), width / 2, dateY + 13, 4f,
            alpha((int) (0x66 + 0x44 * anim), 1f));

        // низ экрана: имя (нажми, чтобы изменить — запоминается) и подсказка
        boolean nameHover = !editing && nameHit(mx, my);
        if (editing) {
            String shown = "Имя: " + buffer + ((System.currentTimeMillis() / 500) % 2 == 0 ? "_" : " ");
            ctx.drawCenteredTextWithShadow(textRenderer, shown, width / 2, height - 28, 0xFFFFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, "Enter — сохранить, Esc — отмена", width / 2, height - 16, alpha(0x99, 1f));
        } else {
            ctx.drawCenteredTextWithShadow(textRenderer, displayName() + (nameHover ? "  ✎" : ""), width / 2, height - 28,
                alpha(nameHover ? 0xFF : 0x99, 1f));
            if (nameHover)
                ctx.drawCenteredTextWithShadow(textRenderer, "Нажмите, чтобы изменить имя", width / 2, height - 16, alpha(0x99, 1f));
            else if (anim < 0.98f)
                ctx.drawCenteredTextWithShadow(textRenderer, "Кликните для продолжения", width / 2, height - 16,
                    alpha(0x88, 1f - anim));
        }

        if (anim > 0.02f) {
            int cy = by() + Math.round((1f - anim) * 10f);
            for (int i = 0; i < buttons.size(); i++) {
                int cx = bx(i);
                boolean hover = open && Icons.inCircle(mx, my, cx, cy, R);
                hov[i] += ((hover ? 1f : 0f) - hov[i]) * 0.25f;
                Ui.dark(ctx, cx, cy, R, hov[i], anim);
                Icons.drawSoft(ctx, buttons.get(i).icon(), cx, cy, 15, alpha((int) (0xC8 + 0x37 * hov[i]), anim));
                if (hov[i] > 0.05f)
                    ctx.drawCenteredTextWithShadow(textRenderer, buttons.get(i).label(), cx, cy + R + 7,
                        alpha(0xFF, hov[i] * anim));
            }
            smallCircle(ctx, 0, 22, height - 64, "image", "Сменить фон  [" + Math.max(1, Backgrounds.count()) + "]", mx, my);
            smallCircle(ctx, 1, 22, height - 36, "folder", "Папка с фонами", mx, my);
        }

        if (System.currentTimeMillis() < toastUntil)
            ctx.drawCenteredTextWithShadow(textRenderer, toast, width / 2, by() + R + 22, 0xFFFFFFFF);
    }

    private void smallCircle(DrawContext ctx, int idx, int cx, int cy, String icon, String label, int mx, int my) {
        boolean hover = open && Icons.inCircle(mx, my, cx, cy, R);
        shov[idx] += ((hover ? 1f : 0f) - shov[idx]) * 0.25f;
        Ui.dark(ctx, cx, cy, R, shov[idx], anim);
        Icons.drawSoft(ctx, icon, cx, cy, 15, alpha((int) (0xC8 + 0x37 * shov[idx]), anim));
        if (shov[idx] > 0.05f) {
            int w = textRenderer.getWidth(label) + 12;
            Ui.panel(ctx, cx + R + 6, cy - 9, w, 18, 9, 0x88101028, 0x88181838, 0x44FFFFFF);
            ctx.drawTextWithShadow(textRenderer, label, cx + R + 12, cy - 4, 0xFFFFFFFF);
        }
    }

    private void drawBackground(DrawContext ctx) {
        if (Backgrounds.hasImage()) {
            int tw = Backgrounds.texW, th = Backgrounds.texH;
            float sr = (float) width / height, ir = (float) tw / th;
            int rw, rh, u, v;                                  // «cover»: заполняем экран, лишнее обрезаем
            if (ir > sr) { rh = th; rw = Math.round(th * sr); u = (tw - rw) / 2; v = 0; }
            else         { rw = tw; rh = Math.round(tw / sr); u = 0; v = (th - rh) / 2; }
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, Backgrounds.TEX, 0, 0, (float) u, (float) v,
                width, height, rw, rh, tw, th);
        } else {
            ctx.fillGradient(0, 0, width, height, 0xFF0B0B1E, 0xFF1C1A4A);
        }
        ctx.fillGradient(0, 0, width, height, 0x55050515, 0xAA050515); // тёмная вуаль, как на экране блокировки
    }

    // ---------- ввод ----------
    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (editing) { editing = false; return true; }                 // клик мимо — отмена
        if (nameHit(mx, my)) { editing = true; buffer = displayName(); return true; }
        if (!open) { open = true; return true; }
        for (int i = 0; i < buttons.size(); i++) {
            if (Icons.inCircle(mx, my, bx(i), by(), R)) { run(i); return true; }
        }
        if (Icons.inCircle(mx, my, 22, height - 64, R)) { Backgrounds.next(); return true; }
        if (Icons.inCircle(mx, my, 22, height - 36, R)) {
            Util.getOperatingSystem().open(Backgrounds.DIR.toFile());
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (editing) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { ProfileName.set(buffer); editing = false; }
            else if (key == GLFW.GLFW_KEY_ESCAPE) editing = false;
            else if (key == GLFW.GLFW_KEY_BACKSPACE && !buffer.isEmpty()) buffer = buffer.substring(0, buffer.length() - 1);
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (editing) {
            if (input.codepoint() >= 32 && buffer.length() < 16) buffer += new String(Character.toChars(input.codepoint()));
            return true;
        }
        return super.charTyped(input);
    }

    /** Перетаскивание картинки в окно игры = новый фон. */
    @Override
    public void onFilesDropped(List<Path> paths) {
        for (Path p : paths) {
            String n = p.getFileName().toString().toLowerCase();
            if (n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg")) {
                Backgrounds.addAndSelect(p);
                toast = "Фон установлен: " + p.getFileName();
                toastUntil = System.currentTimeMillis() + 3000;
                return;
            }
        }
        toast = "Нужен файл png или jpg";
        toastUntil = System.currentTimeMillis() + 3000;
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
