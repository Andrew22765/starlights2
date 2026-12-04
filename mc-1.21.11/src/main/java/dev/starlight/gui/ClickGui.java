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

import java.util.Map;

/** ClickGUI в стиле видео: большой заголовок, матовые панели, описание функции при наведении. */
public class ClickGui extends Screen {
    private static final int ROW = 16, HEAD = 24, GAP = 10;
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
    private boolean searching;
    private String query = "";

    public ClickGui() { super(Text.literal("Starlight")); }

    private boolean matches(Module m) {
        return query.isEmpty() || m.name.toLowerCase().contains(query.toLowerCase());
    }

    private int pw() {
        int n = Category.values().length;
        return Math.max(72, Math.min(112, (width - 40 - (n - 1) * GAP) / n));
    }

    private int rowsMax() {
        int best = 1;
        for (Category c : Category.values()) {
            int n = 0;
            for (Module m : ModuleManager.MODULES) if (m.category == c) n++;
            best = Math.max(best, n);
        }
        return best;
    }

    private int left() { return (width - (Category.values().length * (pw() + GAP) - GAP)) / 2; }
    private int top() { return Math.max(80, height * 29 / 100); }

    /** Функция под курсором (та же геометрия, что и при отрисовке). */
    private Module moduleAt(double mx, double my) {
        int w = pw(), x = left();
        for (Category c : Category.values()) {
            int y = top() + HEAD;
            for (Module m : ModuleManager.MODULES) {
                if (m.category != c || !matches(m)) continue;
                if (mx >= x && mx <= x + w && my >= y && my < y + ROW) return m;
                y += ROW;
            }
            x += w + GAP;
        }
        return null;
    }

    private int indexOf(Category c) {
        int i = 0;
        for (Category k : Category.values()) { if (k == c) return i; i++; }
        return 0;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        Module m = moduleAt(mx, my);
        if (m != null && m.hasValue() && vAmount != 0) { m.stepValue(vAmount > 0 ? 1 : -1); ModuleConfig.save(); return true; }
        return super.mouseScrolled(mx, my, hAmount, vAmount);
    }

    private void bigText(DrawContext ctx, Text t, int cx, int y, float s, int color) {
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(s, s);
        ctx.drawCenteredTextWithShadow(textRenderer, t, Math.round(cx / s), Math.round(y / s), color);
        ctx.getMatrices().popMatrix();
    }

    private void catIcon(DrawContext ctx, Category c, int x, int y, int col) {
        switch (c) {
            case COMBAT -> { Ui.ring(ctx, x + 4, y + 4, 3, 4, col); ctx.fill(x + 3, y + 3, x + 6, y + 6, col); }
            case MOVEMENT -> { ctx.fill(x + 3, y, x + 6, y + 9, col); ctx.fill(x, y + 3, x + 9, y + 6, col); }
            case VISUALS -> {
                ctx.fill(x + 2, y + 2, x + 7, y + 3, col); ctx.fill(x, y + 3, x + 9, y + 6, col); ctx.fill(x + 2, y + 6, x + 7, y + 7, col);
                ctx.fill(x + 3, y + 3, x + 6, y + 6, 0xFF1A1A33);
            }
            case PLAYER -> { ctx.fill(x + 3, y, x + 6, y + 3, col); ctx.fill(x + 1, y + 4, x + 8, y + 9, col); }
            default -> { ctx.fill(x, y + 4, x + 2, y + 6, col); ctx.fill(x + 3, y + 4, x + 5, y + 6, col); ctx.fill(x + 7, y + 4, x + 9, y + 6, col); }
        }
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        renderInGameBackground(ctx);
        ctx.fillGradient(0, 0, width, height, 0x22FFFFFF, 0x44101030);   // лёгкая «матовая» вуаль

        int w = pw(), top = top();
        Module hovered = moduleAt(mx, my);
        String sub = hovered != null ? DESC.getOrDefault(hovered.name, hovered.name) : "Наведите на функцию, чтобы увидеть описание";

        bigText(ctx, Text.literal("Большой функционал").formatted(Formatting.BOLD), width / 2, top - 62, 3f, 0x99FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, sub, width / 2, top - 22, 0xDDFFFFFF);

        int panelH = HEAD + rowsMax() * ROW + 8;
        int x = left();
        for (Category c : Category.values()) {
            Ui.panel(ctx, x, top, w, panelH, 8, 0x44FFFFFF, 0x1FFFFFFF, 0x30FFFFFF);
            String name = c.name().charAt(0) + c.name().substring(1).toLowerCase();
            ctx.drawTextWithShadow(textRenderer, Text.literal(name).formatted(Formatting.BOLD), x + 10, top + 8, 0xFFFFFFFF);
            catIcon(ctx, c, x + w - 19, top + 8, 0xFF000000 | AccentModule.accent());

            int y = top + HEAD;
            for (Module m : ModuleManager.MODULES) {
                if (m.category != c || !matches(m)) continue;
                boolean on = m.isEnabled(), hv = m == hovered;
                if (hv) Ui.panel(ctx, x + 4, y, w - 8, ROW - 2, 4, 0x2AFFFFFF, 0x20FFFFFF, 0);
                ctx.drawTextWithShadow(textRenderer, m.name, x + 10, y + 3, on || hv ? 0xFFFFFFFF : 0x99FFFFFF);
                if (m.hasValue()) {
                    int by = y + 3;
                    ctx.drawTextWithShadow(textRenderer, "-", x + w - 40, by, 0xFFFFFFFF);
                    ctx.drawCenteredTextWithShadow(textRenderer, m.valueLabel(), x + w - 24, by, on ? 0xFFFFFFFF : 0x99FFFFFF);
                    ctx.drawTextWithShadow(textRenderer, "+", x + w - 12, by, 0xFFFFFFFF);
                } else if (on) ctx.drawTextWithShadow(textRenderer, "✔", x + w - 16, y + 3, 0xFF000000 | AccentModule.accent());
                y += ROW;
            }
            x += w + GAP;
        }

        String hint = searching ? "Поиск: " + query + "_" : "Чтобы открыть поиск нажмите Ctrl + F";
        ctx.drawCenteredTextWithShadow(textRenderer, hint, width / 2, height - 36, 0xFFCCCCCC);
        ctx.drawCenteredTextWithShadow(textRenderer, "ПКМ по Visuals → Friends: список друзей", width / 2, height - 24, 0xFF9999BB);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int button = click.button();
        Module m = moduleAt(mx, my);
        if (m != null && m.hasValue()) {
            int rx = left() + indexOf(m.category) * (pw() + GAP) + pw();
            if (mx >= rx - 44 && mx < rx - 34) { m.stepValue(-1); ModuleConfig.save(); return true; }
            if (mx >= rx - 16 && mx < rx - 4) { m.stepValue(1); ModuleConfig.save(); return true; }
        }
        if (m != null) {
            if (button == 1 && m.name.equals("Friends")) { client.setScreen(new FriendsScreen(this)); return true; }
            m.toggle();
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key(), mods = input.modifiers();
        if (key == GLFW.GLFW_KEY_F && (mods & GLFW.GLFW_MOD_CONTROL) != 0) { searching = true; return true; }
        if (searching) {
            if (key == GLFW.GLFW_KEY_ESCAPE) { searching = false; query = ""; return true; }
            if (key == GLFW.GLFW_KEY_BACKSPACE && !query.isEmpty()) { query = query.substring(0, query.length() - 1); return true; }
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (searching) { query += new String(Character.toChars(input.codepoint())); return true; }
        return super.charTyped(input);
    }

    @Override
    public boolean shouldPause() { return false; }
}
