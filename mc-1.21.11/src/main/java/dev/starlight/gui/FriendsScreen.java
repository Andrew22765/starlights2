package dev.starlight.gui;

import dev.starlight.friends.FriendManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.client.gui.Click;


import java.util.ArrayList;
import java.util.List;

/** Экран друзей (открывается из ClickGUI: ПКМ по Visuals → Friends). */
public class FriendsScreen extends Screen {
    private static final int ROW = 24, MAX_ROWS = 7, MAX_NEARBY = 6;
    private final Screen parent;
    private TextFieldWidget nameField, addrField;
    private int friendsTop;
    private List<FriendManager.Friend> shown = List.of();
    private int hidden;
    private String note = "";

    private record Pill(int x, int y, int w, int h, String label, Runnable action) {}
    private final List<Pill> pills = new ArrayList<>();

    private void pill(int x, int y, int w, int h, String label, Runnable action) {
        pills.add(new Pill(x, y, w, h, label, action));
    }

    public FriendsScreen(Screen parent) {
        super(Text.literal("Друзья"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        pills.clear();
        int cx = width / 2, top = 30;

        nameField = new TextFieldWidget(textRenderer, cx - 150, top, 110, 20, Text.literal("Ник"));
        nameField.setPlaceholder(Text.literal("Ник"));
        nameField.setMaxLength(32);
        addDrawableChild(nameField);

        addrField = new TextFieldWidget(textRenderer, cx - 36, top, 120, 20, Text.literal("Адрес"));
        addrField.setPlaceholder(Text.literal("Адрес мира (необяз.)"));
        addrField.setMaxLength(100);
        addDrawableChild(addrField);

        pill(cx + 90, top, 60, 20, "Добавить", () -> add(nameField.getText().trim(), addrField.getText().trim()));

        // игроки рядом: добавить в один клик
        int y = top + 36;
        if (client != null && client.world != null) {
            List<String> near = new ArrayList<>();
            for (PlayerEntity p : client.world.getPlayers()) {
                String n = p.getName().getString();
                if (p != client.player && !FriendManager.isFriend(n)) near.add(n);
            }
            int col = 0;
            for (int i = 0; i < Math.min(near.size(), MAX_NEARBY); i++) {
                String n = near.get(i);
                pill(cx - 150 + col * 102, y, 98, 18, "+ " + n, () -> add(n, ""));
                if (++col == 3) { col = 0; y += 20; }
            }
            if (col != 0) y += 20;
        }

        // список друзей
        friendsTop = y + 22;
        List<FriendManager.Friend> all = FriendManager.all();
        shown = all.subList(0, Math.min(all.size(), MAX_ROWS));
        hidden = all.size() - shown.size();
        for (int i = 0; i < shown.size(); i++) {
            FriendManager.Friend f = shown.get(i);
            int ry = friendsTop + i * ROW;
            if (!f.address().isBlank()) {
                pill(cx + 40, ry + 1, 56, 18, "Адрес", () -> {
                    client.keyboard.setClipboard(f.address());
                    note = "Адрес " + f.name() + " скопирован";
                });
            }
            pill(cx + 100, ry + 1, 50, 18, "✕", () -> {
                FriendManager.remove(f.name());
                clearAndInit();
            });
        }

        pill(cx - 40, height - 28, 80, 20, "Назад", this::close);
    }

    private void add(String name, String address) {
        if (name.isEmpty() || name.contains(" ")) { note = "Введите ник без пробелов"; return; }
        FriendManager.add(name, address);
        note = "Добавлен: " + name;
        clearAndInit();
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        super.renderBackground(ctx, mx, my, delta);
        Ui.panel(ctx, width / 2 - 162, 6, 324, height - 12, 9, 0x99141432, 0x99181838, 0x44FFFFFF);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        int cx = width / 2;
        ctx.drawCenteredTextWithShadow(textRenderer, "Друзья", cx, 14, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Рядом:", cx - 150, 56, 0xFFBBBBDD);
        ctx.drawTextWithShadow(textRenderer, "Мои друзья (" + FriendManager.all().size() + "):",
            cx - 150, friendsTop - 14, 0xFFBBBBDD);
        for (int i = 0; i < shown.size(); i++) {
            FriendManager.Friend f = shown.get(i);
            int ry = friendsTop + i * ROW;
            Ui.panel(ctx, cx - 154, ry, 308, ROW - 2, 6, 0x2AFFFFFF, 0x1EFFFFFF, 0);
            ctx.drawTextWithShadow(textRenderer, "★ " + f.name(), cx - 146, ry + 7, 0xFFFFFFFF);
        }
        if (hidden > 0)
            ctx.drawTextWithShadow(textRenderer, "…и ещё " + hidden, cx - 150, friendsTop + shown.size() * ROW + 4, 0xFFAAAAAA);
        if (shown.isEmpty())
            ctx.drawTextWithShadow(textRenderer, "Пока никого. Введите ник и нажмите «Добавить».", cx - 150, friendsTop, 0xFFAAAAAA);
        if (!note.isEmpty())
            ctx.drawCenteredTextWithShadow(textRenderer, note, cx, height - 44, 0xFFDDDDEE);

        for (Pill p : pills) {
            boolean hv = mx >= p.x() && mx < p.x() + p.w() && my >= p.y() && my < p.y() + p.h();
            Ui.pill(ctx, p.x(), p.y(), p.w(), p.h(), hv ? 1f : 0f);
            ctx.drawCenteredTextWithShadow(textRenderer, p.label(), p.x() + p.w() / 2, p.y() + (p.h() - 8) / 2, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        for (Pill p : pills)
            if (mx >= p.x() && mx < p.x() + p.w() && my >= p.y() && my < p.y() + p.h()) { p.action().run(); return true; }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public void close() { client.setScreen(parent); }
}
