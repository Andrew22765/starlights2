package dev.starlight.gui;

import dev.starlight.servers.ServerCatalog;
import dev.starlight.servers.ServerEntry;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/** Каталог популярных серверов: онлайн, пинг, «Зайти» и «Добавить в список». */
public class ServerCatalogScreen extends Screen {
    private static final int ROW = 38, GAP = 6, JOIN_W = 54, ADD_W = 22;

    private final Screen parent;
    private final List<ServerEntry> entries = ServerCatalog.load();
    private double scroll;
    private String toast = "";
    private long toastUntil;

    public ServerCatalogScreen(Screen parent) {
        super(Text.literal("Каталог серверов"));
        this.parent = parent;
    }

    @Override
    protected void init() { ServerCatalog.refreshAll(entries); }

    private int left() { return width / 10; }
    private int listW() { return width - 2 * left(); }
    private int top() { return 58; }
    private int bottom() { return height - 40; }
    private int addX() { return left() + listW() - 8 - ADD_W; }
    private int joinX() { return addX() - 6 - JOIN_W; }
    private int rowY(int i) { return top() + i * (ROW + GAP) - (int) scroll; }

    private void bigText(DrawContext ctx, Text t, int cx, int y, float s, int color) {
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(s, s);
        ctx.drawCenteredTextWithShadow(textRenderer, t, Math.round(cx / s), Math.round(y / s), color);
        ctx.getMatrices().popMatrix();
    }

    private void drawRight(DrawContext ctx, String s, int right, int y, int color) {
        ctx.drawTextWithShadow(textRenderer, s, right - textRenderer.getWidth(s), y, color);
    }

    private static int pingColor(long ms) { return ms < 80 ? 0xFF7CFC8A : ms < 200 ? 0xFFFFD166 : 0xFFFF6B6B; }

    private boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    private void say(String s) { toast = s; toastUntil = System.currentTimeMillis() + 2500; }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        renderInGameBackground(ctx);
        ctx.fillGradient(0, 0, width, height, 0x66050515, 0xCC050515);

        bigText(ctx, Text.literal("Каталог серверов").formatted(Formatting.BOLD), width / 2, 14, 2f, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Онлайн и пинг обновляются сами. Свои серверы — в config/starlight/servers.txt",
            width / 2, 38, 0xFF9999BB);

        double maxScroll = Math.max(0, entries.size() * (ROW + GAP) - (bottom() - top()));
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        ctx.enableScissor(left() - 2, top(), left() + listW() + 2, bottom());
        for (int i = 0; i < entries.size(); i++) {
            int y = rowY(i);
            if (y + ROW < top() || y > bottom()) continue;
            ServerEntry e = entries.get(i);
            boolean rowHover = in(mx, my, left(), y, listW(), ROW) && my >= top() && my < bottom();
            Ui.panel(ctx, left(), y, listW(), ROW, 8, rowHover ? 0x77181838 : 0x55141432, rowHover ? 0x77201F48 : 0x55181838, 0x33FFFFFF);

            int dot = e.state == ServerEntry.ONLINE ? 0xFF7CFC8A : e.state == ServerEntry.OFFLINE ? 0xFFFF6B6B : 0xFF9999BB;
            Ui.panel(ctx, left() + 10, y + ROW / 2 - 3, 7, 7, 3, dot, dot, 0);

            int right = joinX() - 12;
            String pl = e.state == ServerEntry.ONLINE ? e.players + " / " + e.max : e.state == ServerEntry.LOADING ? "…" : "не в сети";
            int plCol = e.state == ServerEntry.ONLINE ? 0xFFFFFFFF : 0xFF9999BB;
            if (e.state == ServerEntry.ONLINE && e.ping >= 0) drawRight(ctx, e.ping + " ms", right, y + ROW / 2 - 4, pingColor(e.ping));
            int pingW = e.state == ServerEntry.ONLINE && e.ping >= 0 ? 48 : 0;
            drawRight(ctx, pl, right - pingW, y + ROW / 2 - 4, plCol);

            int tx = left() + 26, avail = right - pingW - textRenderer.getWidth(pl) - 14 - tx;
            String l1 = e.name + "  " + e.address;
            ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(e.name, Math.max(20, avail)), tx, y + 7, 0xFFFFFFFF);
            int nameW = textRenderer.getWidth(e.name);
            if (avail - nameW > 40)
                ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(e.address, avail - nameW - 10), tx + nameW + 8, y + 7, 0xFF8888AA);
            String l2 = !e.motd.isEmpty() ? e.motd : e.version;
            if (!l2.isEmpty())
                ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(l2, Math.max(20, avail)), tx, y + 21, 0xFFAAAACC);

            boolean hj = in(mx, my, joinX(), y + 9, JOIN_W, 20) && my >= top() && my < bottom();
            boolean ha = in(mx, my, addX(), y + 9, ADD_W, 20) && my >= top() && my < bottom();
            Ui.pill(ctx, joinX(), y + 9, JOIN_W, 20, hj ? 1f : 0f);
            ctx.drawCenteredTextWithShadow(textRenderer, "Зайти", joinX() + JOIN_W / 2, y + 15, 0xFFFFFFFF);
            Ui.pill(ctx, addX(), y + 9, ADD_W, 20, ha ? 1f : 0f);
            ctx.drawCenteredTextWithShadow(textRenderer, "+", addX() + ADD_W / 2, y + 15, 0xFFFFFFFF);
        }
        ctx.disableScissor();

        int by = height - 30;
        Ui.pill(ctx, width / 2 - 110, by, 100, 20, in(mx, my, width / 2 - 110, by, 100, 20) ? 1f : 0f);
        ctx.drawCenteredTextWithShadow(textRenderer, "Назад", width / 2 - 60, by + 6, 0xFFFFFFFF);
        Ui.pill(ctx, width / 2 + 10, by, 100, 20, in(mx, my, width / 2 + 10, by, 100, 20) ? 1f : 0f);
        ctx.drawCenteredTextWithShadow(textRenderer, "Обновить", width / 2 + 60, by + 6, 0xFFFFFFFF);

        if (System.currentTimeMillis() < toastUntil)
            ctx.drawCenteredTextWithShadow(textRenderer, toast, width / 2, by - 14, 0xFFE6DAFF);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int button = click.button();
        if (button != 0) return super.mouseClicked(click, doubled);
        int by = height - 30;
        if (in(mx, my, width / 2 - 110, by, 100, 20)) { close(); return true; }
        if (in(mx, my, width / 2 + 10, by, 100, 20)) { ServerCatalog.refreshAll(entries); say("Обновляю…"); return true; }
        if (my >= top() && my < bottom()) {
            for (int i = 0; i < entries.size(); i++) {
                int y = rowY(i);
                if (in(mx, my, joinX(), y + 9, JOIN_W, 20)) { join(entries.get(i)); return true; }
                if (in(mx, my, addX(), y + 9, ADD_W, 20)) { add(entries.get(i)); return true; }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        scroll -= vAmount * 28;
        return true;
    }

    private void join(ServerEntry e) {
        ServerInfo info = new ServerInfo(e.name, e.address, ServerInfo.ServerType.OTHER);
        ConnectScreen.connect(this, client, ServerAddress.parse(e.address), info, false, null);
    }

    private void add(ServerEntry e) {
        ServerList list = new ServerList(client);
        list.loadFile();
        if (list.get(e.address) == null) {
            list.add(new ServerInfo(e.name, e.address, ServerInfo.ServerType.OTHER), false);
            list.saveFile();
            say("Добавлено в ваш список: " + e.name);
        } else {
            say("Уже есть в вашем списке");
        }
    }

    @Override
    public void close() { client.setScreen(parent); }
}
