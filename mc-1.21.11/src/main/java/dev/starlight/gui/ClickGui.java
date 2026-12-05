package dev.starlight.gui;

import dev.starlight.module.*;
import dev.starlight.module.Module;
import dev.starlight.module.impl.AccentModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Меню функций: окно по центру, слева подгруппы, справа функции с плавными переключателями. */
public class ClickGui extends Screen {
    private static final Map<String, String> DESC = Map.ofEntries(
        Map.entry("Cooldowns", "Показывает перезарядки предметов"),
        Map.entry("Hit Sounds", "Звук при попадании по цели"),
        Map.entry("Item Highlighter", "Подсвечивает выпавшие предметы"),
        Map.entry("Auto Sprint", "Автоматический бег"),
        Map.entry("Jump Circle", "Круг на земле при прыжке"),
        Map.entry("Aspect Ratio", "Своё соотношение сторон экрана"),
        Map.entry("Custom Fog", "Настройка тумана"),
        Map.entry("Free Look", "Свободный обзор камеры"),
        Map.entry("Hit Bubbles", "Пузыри при ударе"),
        Map.entry("Particles", "Звёздные частицы вокруг"),
        Map.entry("Target ESP", "Подсветка цели"),
        Map.entry("Friends", "Список друзей (ПКМ — открыть)"),
        Map.entry("Item Physics", "Физика выпавших предметов"),
        Map.entry("FPS & Ping", "FPS и пинг. В чате: двойной клик по плашке — двигать, тянуть угол — размер"),
        Map.entry("Hands", "Руки от первого лица: в чате двойной клик по руке — двигать, угол — размер, на другую — поменять"),
        Map.entry("Info Bar", "Плашка: имя, FPS, пинг и время (имя меняется на главном экране)"),
        Map.entry("Coordinates", "Координаты и направление взгляда"),
        Map.entry("CPS", "Клики в секунду (левая | правая кнопка)"),
        Map.entry("Keystrokes", "Показывает нажатые WASD, мышь и пробел"),
        Map.entry("Armor", "Броня и её прочность"),
        Map.entry("Effects", "Активные эффекты и время"),
        Map.entry("Totems", "Сколько тотемов в инвентаре"),
        Map.entry("Accent Color", "Цвет оформления: − / +, колесо мыши"),
        Map.entry("Rounded UI", "Скругление кнопок и панелей: − / +, колесо мыши, 0 = квадратные"),
        Map.entry("Auto Respawn", "Автоматическое возрождение"),
        Map.entry("Fast Exp", "Быстрый сбор опыта"),
        Map.entry("Middle Click", "Действия на среднюю кнопку"),
        Map.entry("Chat Helper", "Помощник в чате"),
        Map.entry("Death Coords", "Координаты места смерти"),
        Map.entry("Name Protect", "Скрывает ваш ник"),
        Map.entry("Sounds", "Настройка звуков")
    );

    private static final int SB = 124, RH = 34, GAP = 4, SIDE_H = 26, SIDE_GAP = 4, TW = 30;

    private Category current = Category.values()[0];
    private boolean searching;
    private String query = "";
    private double scroll;
    private float selY = -1f, fade = 1f;
    private long last = System.nanoTime();
    private final Map<Module, Float> anim = new HashMap<>();

    public ClickGui() { super(Text.literal("Starlight")); }

    // ---------- геометрия окна
    private int ww() { return Math.min(width - 20, Math.max(440, (int) (width * 0.62))); }
    private int wh() { return Math.min(height - 20, Math.max(260, (int) (height * 0.72))); }
    private int wx() { return (width - ww()) / 2; }
    private int wy() { return (height - wh()) / 2; }
    private int cx() { return wx() + SB + 14; }
    private int cw() { return ww() - SB - 28; }
    private int ctop() { return wy() + 60; }
    private int cbottom() { return wy() + wh() - 28; }
    private int sideY(int i) { return wy() + 44 + i * (SIDE_H + SIDE_GAP); }
    private int rowY(int i) { return ctop() + i * (RH + GAP) - (int) scroll; }

    private List<Module> rows() {
        List<Module> out = new ArrayList<>();
        for (Module m : ModuleManager.MODULES) {
            if (!query.isEmpty()) { if (m.name.toLowerCase().contains(query.toLowerCase())) out.add(m); }
            else if (m.category == current) out.add(m);
        }
        return out;
    }

    private boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    private int fa(int argb) { return (Math.round(((argb >>> 24) & 255) * fade) << 24) | (argb & 0xFFFFFF); }

    private int accent() { return AccentModule.accent() & 0xFFFFFF; }

    private void catIcon(DrawContext ctx, Category c, int x, int y, int col) {
        switch (c) {
            case COMBAT -> { Ui.ring(ctx, x + 4, y + 4, 3, 4, col); ctx.fill(x + 3, y + 3, x + 6, y + 6, col); }
            case MOVEMENT -> { ctx.fill(x + 3, y, x + 6, y + 9, col); ctx.fill(x, y + 3, x + 9, y + 6, col); }
            case VISUALS -> {
                ctx.fill(x + 2, y + 2, x + 7, y + 3, col); ctx.fill(x, y + 3, x + 9, y + 6, col); ctx.fill(x + 2, y + 6, x + 7, y + 7, col);
                ctx.fill(x + 3, y + 3, x + 6, y + 6, 0xFF1A1A33);
            }
            case PLAYER -> { ctx.fill(x + 3, y, x + 6, y + 3, col); ctx.fill(x + 1, y + 4, x + 8, y + 9, col); }
            case HUD -> { ctx.fill(x, y + 1, x + 9, y + 3, col); ctx.fill(x, y + 4, x + 6, y + 6, col); ctx.fill(x, y + 7, x + 9, y + 9, col); }
            default -> { ctx.fill(x, y + 4, x + 2, y + 6, col); ctx.fill(x + 3, y + 4, x + 5, y + 6, col); ctx.fill(x + 7, y + 4, x + 9, y + 6, col); }
        }
    }

    // ---------- отрисовка
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        renderInGameBackground(ctx);
        ctx.fillGradient(0, 0, width, height, 0x22000000, 0x44000010);

        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        float k = Math.min(1f, dt * 14f);
        fade += (1f - fade) * Math.min(1f, dt * 10f);

        int x = wx(), y = wy(), w = ww(), h = wh();
        int acc = accent(), accA = 0xFF000000 | acc;
        Ui.panel(ctx, x, y, w, h, 12, 0xDD1B1B40, 0xDD0C0C24, 0x66FFFFFF);

        // заголовок окна
        Icons.drawSoft(ctx, "logo", x + 20, y + 17, 11, accA);
        ctx.drawTextWithShadow(textRenderer, Text.literal("Starlight").formatted(Formatting.BOLD), x + 32, y + 13, 0xFFFFFFFF);
        String hint = searching ? "Поиск: " + query + ((System.currentTimeMillis() / 500) % 2 == 0 ? "_" : " ") : "Ctrl+F — поиск";
        ctx.drawTextWithShadow(textRenderer, hint, x + w - 14 - textRenderer.getWidth(hint), y + 13, searching ? 0xFFFFFFFF : 0xFF8D8EAE);
        ctx.fill(x + 10, y + 34, x + w - 10, y + 35, 0x22FFFFFF);

        // подгруппы слева
        Category[] cats = Category.values();
        int curIdx = 0;
        for (int i = 0; i < cats.length; i++) if (cats[i] == current) curIdx = i;
        float targetY = sideY(curIdx);
        selY = selY < 0 ? targetY : selY + (targetY - selY) * k;
        if (query.isEmpty())
            Ui.panel(ctx, x + 8, Math.round(selY), SB - 16, SIDE_H, 8, (0x66 << 24) | acc, (0x33 << 24) | acc, (0xAA << 24) | acc);
        for (int i = 0; i < cats.length; i++) {
            int sy = sideY(i);
            boolean sel = query.isEmpty() && cats[i] == current, hov = in(mx, my, x + 8, sy, SB - 16, SIDE_H);
            int col = sel ? 0xFFFFFFFF : hov ? 0xFFE6E6F8 : 0xFFA9AACB;
            catIcon(ctx, cats[i], x + 18, sy + 9, sel ? accA : col);
            String nm = cats[i] == Category.HUD ? "HUD" : cats[i].name().charAt(0) + cats[i].name().substring(1).toLowerCase();
            ctx.drawTextWithShadow(textRenderer, nm, x + 34, sy + 9, col);
            int on = 0;
            for (Module m : ModuleManager.MODULES) if (m.category == cats[i] && m.isEnabled()) on++;
            if (on > 0) { String b = String.valueOf(on); ctx.drawTextWithShadow(textRenderer, b, x + SB - 16 - textRenderer.getWidth(b), sy + 9, 0xFF8D8EAE); }
        }
        ctx.fill(x + SB, y + 42, x + SB + 1, y + h - 12, 0x22FFFFFF);

        // список функций справа
        List<Module> list = rows();
        String title = !query.isEmpty() ? "Результаты поиска" : current == Category.HUD ? "HUD" : current.name().charAt(0) + current.name().substring(1).toLowerCase();
        ctx.drawTextWithShadow(textRenderer, Text.literal(title).formatted(Formatting.BOLD), cx(), wy() + 42, 0xFFFFFFFF);
        String cnt = list.size() + " функций";
        ctx.drawTextWithShadow(textRenderer, cnt, cx() + cw() - textRenderer.getWidth(cnt), wy() + 42, 0xFF8D8EAE);

        double maxScroll = Math.max(0, list.size() * (RH + GAP) - (cbottom() - ctop()));
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        ctx.enableScissor(cx() - 2, ctop(), cx() + cw() + 2, cbottom());
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int ry = rowY(i);
            float t = anim.getOrDefault(m, m.isEnabled() ? 1f : 0f);
            t += ((m.isEnabled() ? 1f : 0f) - t) * k;
            anim.put(m, t);
            if (ry + RH < ctop() || ry > cbottom()) continue;
            boolean hov = in(mx, my, cx(), ry, cw(), RH) && my >= ctop() && my < cbottom();
            Ui.panel(ctx, cx(), ry, cw(), RH, 8, fa(hov ? 0x66222250 : 0x44181838), fa(hov ? 0x66181838 : 0x44101028), fa(Ui.lerp(0x22FFFFFF, (0x66 << 24) | acc, t)));

            int tx = cx() + cw() - 10 - TW;
            int right = tx - 10;
            if (m.hasValue()) {
                int plusX = tx - 24, labelX = plusX - 44, minusX = labelX - 14;
                ctx.drawTextWithShadow(textRenderer, "-", minusX + 3, ry + 13, fa(0xFFFFFFFF));
                String lab = m.valueLabel();
                ctx.drawCenteredTextWithShadow(textRenderer, lab, labelX + 20, ry + 13, fa(0xFFFFFFFF));
                ctx.drawTextWithShadow(textRenderer, "+", plusX + 3, ry + 13, fa(0xFFFFFFFF));
                right = minusX - 8;
            }
            int avail = right - (cx() + 12);
            ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(m.name, Math.max(20, avail)), cx() + 12, ry + 7,
                fa(Ui.lerp(0xFFD0D0E8, 0xFFFFFFFF, t)));
            String d = DESC.getOrDefault(m.name, "");
            if (!d.isEmpty()) ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(d, Math.max(20, avail)), cx() + 12, ry + 20, fa(0xFF8D8EAE));
            Ui.toggleSmooth(ctx, tx, ry + (RH - 16) / 2, t, acc);
        }
        ctx.disableScissor();
        if (list.isEmpty()) ctx.drawCenteredTextWithShadow(textRenderer, "Ничего не найдено", cx() + cw() / 2, ctop() + 30, 0xFF8D8EAE);

        ctx.drawCenteredTextWithShadow(textRenderer, "ПКМ по Friends — список друзей  ·  колесо — прокрутка", x + w / 2 + SB / 2, y + h - 17, 0xFF6E6F90);
    }

    // ---------- ввод
    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int button = click.button();
        Category[] cats = Category.values();
        for (int i = 0; i < cats.length; i++) {
            if (in(mx, my, wx() + 8, sideY(i), SB - 16, SIDE_H)) {
                if (button == 0) { current = cats[i]; scroll = 0; fade = 0f; query = ""; searching = false; }
                return true;
            }
        }
        if (my >= ctop() && my < cbottom() && mx >= cx() && mx < cx() + cw()) {
            List<Module> list = rows();
            for (int i = 0; i < list.size(); i++) {
                int ry = rowY(i);
                if (my < ry || my >= ry + RH) continue;
                Module m = list.get(i);
                int tx = cx() + cw() - 10 - TW;
                if (m.hasValue() && button == 0) {
                    int plusX = tx - 24, labelX = plusX - 44, minusX = labelX - 14;
                    if (mx >= minusX && mx < minusX + 12 + 4) { m.stepValue(-1); ModuleConfig.save(); return true; }
                    if (mx >= plusX && mx < plusX + 12 + 4) { m.stepValue(1); ModuleConfig.save(); return true; }
                }
                if (button == 1 && m.name.equals("Friends")) { client.setScreen(new FriendsScreen(this)); return true; }
                if (button == 0) { m.toggle(); return true; }
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        if (in(mx, my, cx() - 4, ctop(), cw() + 8, cbottom() - ctop())) {
            List<Module> list = rows();
            int ry = -1;
            for (int i = 0; i < list.size(); i++) {
                int y0 = rowY(i);
                if (my >= y0 && my < y0 + RH) { ry = i; break; }
            }
            if (ry >= 0 && list.get(ry).hasValue() && mx >= cx() + cw() - 10 - TW - 80 && mx < cx() + cw() - 10 - TW) {
                list.get(ry).stepValue(vAmount > 0 ? 1 : -1);
                ModuleConfig.save();
                return true;
            }
            scroll -= vAmount * 24;
            return true;
        }
        return super.mouseScrolled(mx, my, hAmount, vAmount);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key(), mods = input.modifiers();
        if (key == GLFW.GLFW_KEY_F && (mods & GLFW.GLFW_MOD_CONTROL) != 0) { searching = true; return true; }
        if (searching) {
            if (key == GLFW.GLFW_KEY_ESCAPE) { searching = false; query = ""; scroll = 0; return true; }
            if (key == GLFW.GLFW_KEY_BACKSPACE && !query.isEmpty()) { query = query.substring(0, query.length() - 1); scroll = 0; return true; }
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (searching) { query += new String(Character.toChars(input.codepoint())); scroll = 0; return true; }
        return super.charTyped(input);
    }

    @Override
    public boolean shouldPause() { return false; }
}
