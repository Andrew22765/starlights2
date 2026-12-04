package dev.starlight.gui;

import net.minecraft.client.gui.DrawContext;

import java.util.Map;

/** Круглые кнопки и пиксельные иконки (рисуются только через ctx.fill, без текстур). */
public final class Icons {
    private Icons() {}

    private static final Map<String, String[]> ICONS = Map.of(
        // «квадратная» Земля: океан + материки
        "world", new String[] {
            ".....BBBBBB.....",
            "...BBBBBBBBBB...",
            "..BBGGGBBBBBBB..",
            ".BBGGGGGBBBGGBB.",
            ".BBGGGGBBBBGGGB.",
            "BBBBGGGBBBBBGGBB",
            "BBBBBGBBBBBBBBBB",
            "BBBBBBBBGGGBBBBB",
            "BBBBBBBGGGGGBBBB",
            "BBBBBBBGGGGGGBBB",
            ".BBBBBBBGGGGBBB.",
            ".BBBBBBBGGGBBBB.",
            "..BBBBBBBGBBBB..",
            "...BBBBBBBBBB...",
            ".....BBBBBB....."
        },
        // сетевая игра: монитор
        "server", new String[] {
            ".WWWWWWWWWWWWWW.",
            ".WDDDDDDDDDDDDW.",
            ".WDDWWWWWWWWDDW.",
            ".WDDDDDDDDDDDDW.",
            ".WDDWWWWWWDDDDW.",
            ".WDDDDDDDDDDDDW.",
            ".WWWWWWWWWWWWWW.",
            "......WWWW......",
            "......WWWW......",
            "....WWWWWWWW...."
        },
        // друзья: человечек
        "friends", new String[] {
            ".....WWWWWW.....",
            "....WWWWWWWW....",
            "....WWWWWWWW....",
            "....WWWWWWWW....",
            "....WWWWWWWW....",
            ".....WWWWWW.....",
            "................",
            "...WWWWWWWWWW...",
            "..WWWWWWWWWWWW..",
            ".WWWWWWWWWWWWWW.",
            ".WWWWWWWWWWWWWW.",
            ".WWWWWWWWWWWWWW."
        },
        // сетевая игра: два человечка
        "group", new String[] {
            "..BBBB...WWWW...",
            "..BBBB...WWWW...",
            "..BBBB...WWWW...",
            "..BBBB...WWWW...",
            "................",
            ".BBBBBB.WWWWWW..",
            "BBBBBBBWWWWWWWW.",
            "BBBBBBBWWWWWWWW.",
            "BBBBBBBWWWWWWWW."
        },
        // настройки: шестерёнка
        "gear", new String[] {
            ".......WW.......",
            "..WW...WW...WW..",
            "..WWWWWWWWWWWW..",
            "...WWWWWWWWWW...",
            "....WWW..WWW....",
            "WW.WWW....WWW.WW",
            "WWWWW......WWWWW",
            "WWWWW......WWWWW",
            "WW.WWW....WWW.WW",
            "....WWW..WWW....",
            "...WWWWWWWWWW...",
            "..WWWWWWWWWWWW..",
            "..WW...WW...WW..",
            ".......WW......."
        },
        // выход
        "power", new String[] {
            ".......RR.......",
            ".......RR.......",
            "..RR...RR...RR..",
            ".RRR...RR...RRR.",
            "RRR....RR....RRR",
            "RR.....RR.....RR",
            "RR............RR",
            "RR............RR",
            "RRR..........RRR",
            ".RRR........RRR.",
            "..RRRR....RRRR..",
            "....RRRRRRRR...."
        },
        // сменить фон: картинка
        "image", new String[] {
            ".WWWWWWWWWWWWWW.",
            ".WBBBBBBBBBBBBW.",
            ".WBBBBBBBYYBBBW.",
            ".WBBBBBBBYYBBBW.",
            ".WBBBBGBBBBBBBW.",
            ".WBBBGGGBBBGBBW.",
            ".WBBGGGGGBGGGBW.",
            ".WBGGGGGGGGGGGW.",
            ".WWWWWWWWWWWWWW."
        },
        // папка с фонами
        "folder", new String[] {
            "..YYYYY.........",
            ".YYYYYYYYYYYYY..",
            ".YYYYYYYYYYYYYY.",
            ".YYYYYYYYYYYYYY.",
            ".YYYYYYYYYYYYYY.",
            ".YYYYYYYYYYYYYY.",
            ".YYYYYYYYYYYYYY.",
            "..YYYYYYYYYYYY.."
        }
    );

    private static int color(char c) {
        return switch (c) {
            case 'W' -> 0xFFFFFFFF;
            case 'D' -> 0xFF2B1B55;
            case 'B' -> 0xFF4F8BFF;
            case 'G' -> 0xFF5BD16A;
            case 'R' -> 0xFFFF6B6B;
            case 'Y' -> 0xFFFFD166;
            default -> 0;
        };
    }

    /** Иконка по центру (cx, cy), scale — размер одного «пикселя» в px. */
    public static void draw(DrawContext ctx, String name, int cx, int cy, int scale) {
        String[] rows = ICONS.get(name);
        if (rows == null) return;
        int w = rows[0].length() * scale, h = rows.length * scale;
        int x0 = cx - w / 2, y0 = cy - h / 2;
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            int c = 0;
            while (c < row.length()) {
                char ch = row.charAt(c);
                if (ch == '.') { c++; continue; }
                int start = c;
                while (c < row.length() && row.charAt(c) == ch) c++;
                ctx.fill(x0 + start * scale, y0 + r * scale, x0 + c * scale, y0 + (r + 1) * scale, color(ch));
            }
        }
    }

    /** Одноцветная иконка (для тёмного стекла): основной цвет tint, «фоновые» пиксели B — приглушены. */
    public static void drawMono(DrawContext ctx, String name, int cx, int cy, int scale, int tint) {
        String[] rows = ICONS.get(name);
        if (rows == null) return;
        int a = tint >>> 24;
        int dim = (((int) (a * 0.45f)) << 24) | (tint & 0xFFFFFF);
        int w = rows[0].length() * scale, h = rows.length * scale;
        int x0 = cx - w / 2, y0 = cy - h / 2;
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            int c = 0;
            while (c < row.length()) {
                char ch = row.charAt(c);
                if (ch == '.' || ch == 'D') { c++; continue; }
                int start = c;
                while (c < row.length() && row.charAt(c) == ch) c++;
                ctx.fill(x0 + start * scale, y0 + r * scale, x0 + c * scale, y0 + (r + 1) * scale, ch == 'B' ? dim : tint);
            }
        }
    }

    /** Круг с заливкой и тонким кольцом; строки не перекрываются, поэтому полупрозрачность не «двоится». */
    public static void circle(DrawContext ctx, int cx, int cy, int r, int fill, int ring) {
        double ro = r + 0.5, ri = r - 1 + 0.5;
        for (int dy = -r; dy <= r; dy++) {
            int ow = (int) Math.round(Math.sqrt(Math.max(0, ro * ro - dy * dy)));
            int y = cy + dy;
            if (Math.abs(dy) >= r - 1) {                       // верх и низ: сплошное кольцо
                ctx.fill(cx - ow, y, cx + ow, y + 1, ring);
                continue;
            }
            int iw = (int) Math.round(Math.sqrt(Math.max(0, ri * ri - dy * dy)));
            iw = Math.min(iw, ow - 1);
            ctx.fill(cx - ow, y, cx - iw, y + 1, ring);
            ctx.fill(cx + iw, y, cx + ow, y + 1, ring);
            ctx.fill(cx - iw, y, cx + iw, y + 1, fill);
        }
    }

    public static boolean inCircle(double mx, double my, int cx, int cy, int r) {
        double dx = mx - cx, dy = my - cy;
        return dx * dx + dy * dy <= (double) r * r;
    }

    // ---------------------------------------------------------------- плавные иконки (как на видео)

    private interface Shape { float at(float x, float y); }   // 0..1 — насколько точка «закрашена»

    private static float circ(float x, float y, float cx, float cy, float r) {
        return (float) Math.hypot(x - cx, y - cy) - r;
    }

    private static float rrect(float x, float y, float cx, float cy, float hw, float hh, float r) {
        float qx = Math.abs(x - cx) - hw + r, qy = Math.abs(y - cy) - hh + r;
        return (float) (Math.hypot(Math.max(qx, 0), Math.max(qy, 0)) + Math.min(Math.max(qx, qy), 0) - r);
    }

    private static float tri(float x, float y, float ax, float ay, float bx, float by, float cx, float cy) {
        float d1 = (x - bx) * (ay - by) - (ax - bx) * (y - by);
        float d2 = (x - cx) * (by - cy) - (bx - cx) * (y - cy);
        float d3 = (x - ax) * (cy - ay) - (cx - ax) * (y - ay);
        boolean neg = d1 < 0 || d2 < 0 || d3 < 0, pos = d1 > 0 || d2 > 0 || d3 > 0;
        return (neg && pos) ? -1f : 1f;
    }

    private static final Map<String, Shape> SOFT = Map.of(
        // одиночная игра: человечек
        "person", (x, y) -> (circ(x, y, .5f, .29f, .20f) < 0 || (circ(x, y, .5f, .96f, .38f) < 0 && y < .90f)) ? 1f : 0f,
        // сетевая игра: три человечка
        "people", (x, y) -> {
            if (circ(x, y, .5f, .28f, .16f) < 0 || (circ(x, y, .5f, .88f, .31f) < 0 && y < .90f)) return 1f;
            float c = Math.min(circ(x, y, .5f, .28f, .16f), circ(x, y, .5f, .88f, .31f));
            boolean l = circ(x, y, .15f, .42f, .11f) < 0 || (circ(x, y, .15f, .92f, .24f) < 0 && y < .90f);
            boolean r = circ(x, y, .85f, .42f, .11f) < 0 || (circ(x, y, .85f, .92f, .24f) < 0 && y < .90f);
            return (l || r) && c > 0.05f ? 0.65f : 0f;
        },
        // настройки: шестерёнка
        "gear", (x, y) -> {
            float d = circ(x, y, .5f, .5f, .31f);
            for (int k = 0; k < 3; k++) {
                double a = Math.toRadians(k * 60);
                float u = (float) ((x - .5f) * Math.cos(a) + (y - .5f) * Math.sin(a));
                float v = (float) (-(x - .5f) * Math.sin(a) + (y - .5f) * Math.cos(a));
                d = Math.min(d, rrect(u, v, 0, 0, .44f, .095f, .04f));
            }
            return d < 0 && circ(x, y, .5f, .5f, .12f) > 0 ? 1f : 0f;
        },
        // выход: кнопка питания
        "power", (x, y) -> {
            float ring = Math.abs((float) Math.hypot(x - .5f, y - .56f) - .31f) - .055f;
            boolean gap = Math.abs(x - .5f) < .13f && y < .56f;
            return (ring < 0 && !gap) || rrect(x, y, .5f, .27f, .055f, .21f, .05f) < 0 ? 1f : 0f;
        },
        // сменить фон: картинка
        "image", (x, y) -> {
            float outer = rrect(x, y, .5f, .5f, .46f, .38f, .10f);
            float inner = rrect(x, y, .5f, .5f, .37f, .29f, .04f);
            if (outer < 0 && inner > 0) return 1f;
            if (inner < 0 && (circ(x, y, .68f, .36f, .07f) < 0
                || tri(x, y, .16f, .72f, .40f, .44f, .64f, .72f) > 0
                || tri(x, y, .45f, .72f, .62f, .52f, .84f, .72f) > 0)) return 1f;
            return 0f;
        },
        // папка с фонами
        "folder", (x, y) -> Math.min(rrect(x, y, .5f, .60f, .45f, .27f, .07f), rrect(x, y, .27f, .30f, .22f, .08f, .04f)) < 0 ? 1f : 0f
    );


    // ---------------------------------------------------------------- тонкие иконки для плашки Info Bar
    private static float seg(float x, float y, float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay;
        float t = Math.max(0f, Math.min(1f, ((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy)));
        return (float) Math.hypot(x - (ax + t * dx), y - (ay + t * dy));
    }

    private static final Map<String, Shape> EXTRA = new java.util.HashMap<>();
    static {
        // человек (контур)
        EXTRA.put("user", (x, y) -> (Math.abs((float) Math.hypot(x - .5f, y - .28f) - .17f) < .06f
            || (Math.abs((float) Math.hypot(x - .5f, y - 1.02f) - .33f) < .06f && y < .92f)) ? 1f : 0f);
        // спидометр
        EXTRA.put("gauge", (x, y) -> ((Math.abs((float) Math.hypot(x - .5f, y - .66f) - .40f) < .07f && y < .70f)
            || seg(x, y, .5f, .66f, .72f, .40f) < .06f || circ(x, y, .5f, .66f, .08f) < 0) ? 1f : 0f);
        // вайфай / сеть
        EXTRA.put("wifi", (x, y) -> {
            float dx = Math.abs(x - .5f), dy = .86f - y;
            if (circ(x, y, .5f, .86f, .07f) < 0) return 1f;
            if (dy <= 0 || dx > dy) return 0f;
            float d = (float) Math.hypot(x - .5f, y - .86f);
            return (Math.abs(d - .25f) < .05f || Math.abs(d - .47f) < .05f || Math.abs(d - .69f) < .05f) ? 1f : 0f;
        });
        // часы
        EXTRA.put("clock", (x, y) -> (Math.abs((float) Math.hypot(x - .5f, y - .5f) - .40f) < .065f
            || seg(x, y, .5f, .5f, .5f, .22f) < .055f || seg(x, y, .5f, .5f, .70f, .60f) < .055f) ? 1f : 0f);
        // логотип: ромб с вырезом
        EXTRA.put("logo", (x, y) -> {
            float d = Math.abs(x - .5f) + Math.abs(y - .5f);
            return (d < .46f && d > .20f) || d < .08f ? 1f : 0f;
        });
    }

    private static final Map<String, float[]> SOFT_CACHE = new java.util.HashMap<>();

    private static float[] softMask(String name, int n) {
        String key = name + ":" + n;
        float[] m = SOFT_CACHE.get(key);
        if (m != null) return m;
        Shape sh = SOFT.get(name);
        if (sh == null) sh = EXTRA.get(name);
        m = new float[n * n];
        if (sh != null) {
            final int ss = 4;
            for (int py = 0; py < n; py++) {
                for (int px = 0; px < n; px++) {
                    float sum = 0;
                    for (int sy = 0; sy < ss; sy++)
                        for (int sx = 0; sx < ss; sx++)
                            sum += sh.at((px + (sx + .5f) / ss) / n, (py + (sy + .5f) / ss) / n);
                    m[py * n + px] = sum / (ss * ss);
                }
            }
        }
        SOFT_CACHE.put(key, m);
        return m;
    }

    /** Плавная иконка n×n пикселей по центру (cx, cy); tint — цвет с общей прозрачностью. */
    public static void drawSoft(DrawContext ctx, String name, int cx, int cy, int n, int tint) {
        float[] m = softMask(name, n);
        int baseA = tint >>> 24, rgb = tint & 0xFFFFFF;
        int x0 = cx - n / 2, y0 = cy - n / 2;
        for (int py = 0; py < n; py++) {
            int px = 0;
            while (px < n) {
                int lvl = Math.round(m[py * n + px] * 8);
                if (lvl == 0) { px++; continue; }
                int start = px;
                while (px < n && Math.round(m[py * n + px] * 8) == lvl) px++;
                ctx.fill(x0 + start, y0 + py, x0 + px, y0 + py + 1, ((baseA * lvl / 8) << 24) | rgb);
            }
        }
    }
}
