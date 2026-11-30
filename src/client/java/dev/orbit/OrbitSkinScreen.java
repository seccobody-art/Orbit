package dev.orbit;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class OrbitSkinScreen extends Screen {

    private static final int BG = -267251176;
    private static final int HEADER = -15066588;
    private static final int SIDEBAR = -15329762;
    private static final int CARD = -14540242;
    private static final int CARD_HOVER = -13882308;
    private static final int ACCENT = -10777345;
    private static final int ACCENT_HOVER = -8740097;
    private static final int TEXT = -1;
    private static final int MUTED = -7697760;
    private static final int ERROR = 0xFFFF6B6B;
    private static final int INPUT_BG = 0xFF0B0B10;

    private static final int HEADER_H = 22;
    private static final int SIDE_W = 84;
    private static final int RIGHT_W = 112;
    private static final int CARD_SIZE = 56;
    private static final int GAP = 4;
    private static final int MAX_NAME = 20;

    private static final String UNNAMED = "\u0130simsiz";
    private static final String DUPLICATE = "Bu isimde bir skin zaten var";
    private static final String DUPLICATE_L1 = "Bu isimde bir skin";
    private static final String DUPLICATE_L2 = "zaten var";
    private static final String[] TABS = {"Skinler", "Emote", "Sosyal"};

    private static final String NAMES_FILE = "names.properties";
    private static final String MODEL_PREFIX = "model:";

    // Ekran klavyesi satirlari (Turkce Q)
    private static final String[] KB_ROWS = {
            "1234567890",
            "qwertyu\u0131op\u011f\u00fc",
            "asdfghjkl\u015fi",
            "zxcvbnm\u00f6\u00e7.-_"
    };

    private final Screen parent;
    private final List<SkinEntry> skins = new ArrayList<>();
    private final Properties names = new Properties();
    private Path namesPath;

    private int selected = -1;
    private int scroll = 0;
    private int tab = 0;

    private boolean editing = false;
    private final StringBuilder editBuf = new StringBuilder();
    private String editError = null;
    private boolean kbShift = false;

    // Fiziksel klavye icin yedek yazma yolu
    private int pendingKey = -1;
    private boolean pendingShift = false;
    private long pendingAt = 0L;
    private long lastCharAt = 0L;

    private int px, py, pw, ph;
    private int gridX, gridY, gridW, cols, rowsVisible;
    private int rpX, rpY, rpH;

    private static final class SkinEntry {
        final Path path;
        final String file;
        boolean slim;
        boolean loaded;
        SkinRenderer.Texture tex;
        int[] cardRuns;

        SkinEntry(Path path) {
            this.path = path;
            this.file = path.getFileName().toString();
            this.slim = file.toLowerCase(Locale.ROOT).endsWith("_slim.png");
        }

        SkinRenderer.Texture texture() {
            if (!loaded) {
                loaded = true;
                tex = SkinRenderer.load(path, slim);
            }
            return tex;
        }

        void reload() {
            loaded = false;
            tex = null;
            cardRuns = null;
        }
    }

    public OrbitSkinScreen(Component title, Screen parent) {
        super(title);
        this.parent = parent;
    }

    @Override
    protected void init() {
        skins.clear();
        names.clear();
        try {
            Path root = FabricLoader.getInstance().getGameDir().resolve("orbit");
            Path dir = root.resolve("skins");
            Files.createDirectories(dir);
            namesPath = root.resolve(NAMES_FILE);
            if (Files.exists(namesPath)) {
                try (Reader r = Files.newBufferedReader(namesPath, StandardCharsets.UTF_8)) {
                    names.load(r);
                }
            }
            try (Stream<Path> s = Files.list(dir)) {
                s.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png"))
                        .sorted()
                        .forEach(p -> {
                            SkinEntry e = new SkinEntry(p);
                            String m = names.getProperty(MODEL_PREFIX + e.file);
                            if (m != null) e.slim = m.equals("slim");
                            skins.add(e);
                        });
            }
        } catch (IOException e) {
            OrbitClient.LOGGER.error("Skin klasoru okunamadi", e);
        }
        if (selected >= skins.size()) selected = skins.isEmpty() ? -1 : skins.size() - 1;
        if (selected < 0) editing = false;
    }

    private void saveNames() {
        if (namesPath == null) return;
        try (Writer w = Files.newBufferedWriter(namesPath, StandardCharsets.UTF_8)) {
            names.store(w, "Orbit skin isimleri");
        } catch (IOException e) {
            OrbitClient.LOGGER.error("Skin isimleri kaydedilemedi", e);
        }
    }

    private String customName(int i) {
        return names.getProperty(skins.get(i).file);
    }

    private String displayName(int i) {
        String n = customName(i);
        return n == null || n.isBlank() ? UNNAMED : n;
    }

    private void toggleModel() {
        if (selected < 0 || selected >= skins.size()) return;
        SkinEntry s = skins.get(selected);
        s.slim = !s.slim;
        s.reload();
        names.setProperty(MODEL_PREFIX + s.file, s.slim ? "slim" : "classic");
        saveNames();
    }

    private void startEdit() {
        if (selected < 0) return;
        editing = true;
        editError = null;
        kbShift = false;
        pendingKey = -1;
        editBuf.setLength(0);
        String n = customName(selected);
        if (n != null) editBuf.append(n);
    }

    private void commitEdit() {
        String n = editBuf.toString().trim();
        String file = skins.get(selected).file;
        if (n.isEmpty() || n.equalsIgnoreCase(UNNAMED)) {
            names.remove(file);
        } else {
            for (int i = 0; i < skins.size(); i++) {
                if (i != selected && displayName(i).equalsIgnoreCase(n)) {
                    editError = DUPLICATE;
                    return;
                }
            }
            names.setProperty(file, n);
        }
        saveNames();
        editing = false;
        editError = null;
        pendingKey = -1;
    }

    private void insertCp(int cp) {
        if (cp >= 32 && cp != 127 && editBuf.codePointCount(0, editBuf.length()) < MAX_NAME) {
            editBuf.appendCodePoint(cp);
            editError = null;
        }
    }

    private void backspace() {
        if (editBuf.length() > 0) {
            editBuf.deleteCharAt(editBuf.length() - 1);
            editError = null;
        }
    }

    private static boolean isPrintableKey(int key) {
        return key == 32 || (key >= 48 && key <= 57) || (key >= 65 && key <= 90);
    }

    private void flushPendingKey() {
        if (pendingKey < 0) return;
        int key = pendingKey;
        pendingKey = -1;
        if (lastCharAt >= pendingAt) return;
        int cp;
        if (key >= 65 && key <= 90) {
            cp = pendingShift ? key : key + 32;
        } else {
            cp = key;
        }
        insertCp(cp);
    }

    // ---------- Ekran klavyesi ----------

    private int kbCell() {
        return Math.max(10, Math.min(18, (gridW + 2) / 12 - 2));
    }

    private String kbLabel(char ch) {
        String s = String.valueOf(ch);
        return kbShift ? s.toUpperCase(Locale.forLanguageTag("tr")) : s;
    }

    private void drawKeyboard(GuiGraphicsExtractor g, int mx, int my) {
        int cell = kbCell();
        int step = cell + 2;
        for (int r = 0; r < KB_ROWS.length; r++) {
            String row = KB_ROWS[r];
            for (int i = 0; i < row.length(); i++) {
                int x = gridX + i * step;
                int y = gridY + r * step;
                button(g, x, y, cell, cell, kbLabel(row.charAt(i)),
                        inside(mx, my, x, y, cell, cell), CARD, CARD_HOVER);
            }
        }
        int cy = gridY + KB_ROWS.length * step;
        int shiftW = 2 * step - 2;
        int spaceX = gridX + 2 * step;
        int spaceW = 6 * step - 2;
        int delX = gridX + 8 * step;
        int okX = gridX + 10 * step;
        button(g, gridX, cy, shiftW, cell, "Shift",
                inside(mx, my, gridX, cy, shiftW, cell),
                kbShift ? ACCENT : CARD, kbShift ? ACCENT_HOVER : CARD_HOVER);
        button(g, spaceX, cy, spaceW, cell, "Bosluk",
                inside(mx, my, spaceX, cy, spaceW, cell), CARD, CARD_HOVER);
        button(g, delX, cy, shiftW, cell, "Sil",
                inside(mx, my, delX, cy, shiftW, cell), CARD, CARD_HOVER);
        button(g, okX, cy, shiftW, cell, "Tamam",
                inside(mx, my, okX, cy, shiftW, cell), ACCENT, ACCENT_HOVER);
    }

    private boolean keyboardClick(double mx, double my) {
        int cell = kbCell();
        int step = cell + 2;
        for (int r = 0; r < KB_ROWS.length; r++) {
            String row = KB_ROWS[r];
            for (int i = 0; i < row.length(); i++) {
                int x = gridX + i * step;
                int y = gridY + r * step;
                if (inside(mx, my, x, y, cell, cell)) {
                    insertCp(kbLabel(row.charAt(i)).codePointAt(0));
                    kbShift = false;
                    return true;
                }
            }
        }
        int cy = gridY + KB_ROWS.length * step;
        int shiftW = 2 * step - 2;
        int spaceX = gridX + 2 * step;
        int spaceW = 6 * step - 2;
        int delX = gridX + 8 * step;
        int okX = gridX + 10 * step;
        if (inside(mx, my, gridX, cy, shiftW, cell)) {
            kbShift = !kbShift;
            return true;
        }
        if (inside(mx, my, spaceX, cy, spaceW, cell)) {
            insertCp(' ');
            return true;
        }
        if (inside(mx, my, delX, cy, shiftW, cell)) {
            backspace();
            return true;
        }
        if (inside(mx, my, okX, cy, shiftW, cell)) {
            flushPendingKey();
            commitEdit();
            return true;
        }
        return false;
    }

    // ---------- Yerlesim ve cizim ----------

    private void layout() {
        pw = Math.min(width - 16, 470);
        ph = Math.min(height - 16, 260);
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        gridX = px + SIDE_W + 8;
        gridY = py + HEADER_H + 8;
        gridW = pw - SIDE_W - RIGHT_W - 24;
        cols = Math.max(1, (gridW + GAP) / (CARD_SIZE + GAP));
        rowsVisible = Math.max(1, (ph - HEADER_H - 16 + GAP) / (CARD_SIZE + GAP));

        rpX = px + pw - RIGHT_W - 8;
        rpY = py + HEADER_H + 8;
        rpH = ph - HEADER_H - 16;

        int totalRows = (skins.size() + cols - 1) / cols;
        int maxScroll = Math.max(0, totalRows - rowsVisible);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    private String fit(String s, int maxW) {
        if (this.font.width(s) <= maxW) return s;
        String cut = s;
        while (cut.length() > 1 && this.font.width(cut + "...") > maxW) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut + "...";
    }

    private void centered(GuiGraphicsExtractor g, String s, int cx, int y, int color) {
        g.text(this.font, s, cx - this.font.width(s) / 2, y, color, true);
    }

    private void button(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean hover, int color,
                        int hoverColor) {
        g.fill(x, y, x + w, y + h, hover ? hoverColor : color);
        centered(g, label, x + w / 2, y + (h - 8) / 2, TEXT);
    }

    private int btn0Y() { return rpY + rpH - 64; }
    private int btn1Y() { return rpY + rpH - 44; }
    private int btn2Y() { return rpY + rpH - 24; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractRenderState(g, mx, my, delta);
        layout();

        if (editing && pendingKey >= 0 && System.currentTimeMillis() - pendingAt > 80L) {
            flushPendingKey();
        }

        g.fill(px, py, px + pw, py + ph, BG);
        g.fill(px, py, px + pw, py + HEADER_H, HEADER);
        g.fill(px, py + HEADER_H, px + pw, py + HEADER_H + 1, ACCENT);
        g.text(this.font, "Orbit", px + 10, py + 7, ACCENT, true);
        g.text(this.font, "Skin Yoneticisi", px + 48, py + 7, MUTED, true);
        g.text(this.font, "X", px + pw - 14, py + 7, TEXT, true);

        g.fill(px, py + HEADER_H + 1, px + SIDE_W, py + ph, SIDEBAR);
        for (int i = 0; i < TABS.length; i++) {
            int ty = py + HEADER_H + 8 + i * 24;
            boolean active = i == tab;
            boolean hover = inside(mx, my, px + 6, ty, SIDE_W - 12, 20);
            if (active) {
                g.fill(px + 6, ty, px + SIDE_W - 6, ty + 20, CARD_HOVER);
                g.fill(px + 6, ty, px + 9, ty + 20, ACCENT);
            } else if (hover) {
                g.fill(px + 6, ty, px + SIDE_W - 6, ty + 20, CARD);
            }
            g.text(this.font, TABS[i], px + 16, ty + 6, active ? TEXT : MUTED, true);
        }

        if (tab != 0) {
            g.text(this.font, "Yakinda", gridX, gridY + 4, MUTED, true);
            return;
        }

        if (skins.isEmpty()) {
            g.text(this.font, "orbit/skins klasorune PNG skin at", gridX, gridY + 4, MUTED, true);
        }

        if (editing) {
            drawKeyboard(g, mx, my);
        } else {
            drawGrid(g, mx, my);
        }
        drawRightPanel(g, mx, my);
    }

    private void drawGrid(GuiGraphicsExtractor g, int mx, int my) {
        int first = scroll * cols;
        int last = Math.min(skins.size(), first + cols * rowsVisible);
        for (int i = first; i < last; i++) {
            int c = (i - first) % cols;
            int r = (i - first) / cols;
            int x = gridX + c * (CARD_SIZE + GAP);
            int y = gridY + r * (CARD_SIZE + GAP);
            boolean hover = inside(mx, my, x, y, CARD_SIZE, CARD_SIZE);
            boolean sel = i == selected;

            g.fill(x, y, x + CARD_SIZE, y + CARD_SIZE, hover ? CARD_HOVER : CARD);

            int vw = CARD_SIZE - 4;
            int vh = CARD_SIZE - 16;
            drawSkin(g, skins.get(i), x + 2, y + 2, vw, vh, 1.1, hover);

            String name = fit(displayName(i), CARD_SIZE - 6);
            boolean unnamed = customName(i) == null;
            centered(g, name, x + CARD_SIZE / 2, y + CARD_SIZE - 11, unnamed && !sel ? MUTED : TEXT);

            if (sel) outline(g, x, y, CARD_SIZE, CARD_SIZE, ACCENT);
        }

        int totalRows = (skins.size() + cols - 1) / cols;
        if (totalRows > rowsVisible) {
            int trackH = rowsVisible * (CARD_SIZE + GAP) - GAP;
            int barH = Math.max(10, trackH * rowsVisible / totalRows);
            int barY = gridY + (trackH - barH) * scroll / (totalRows - rowsVisible);
            int bx = gridX + gridW + 4;
            g.fill(bx, gridY, bx + 3, gridY + trackH, CARD);
            g.fill(bx, barY, bx + 3, barY + barH, ACCENT);
        }
    }

    private void drawSkin(GuiGraphicsExtractor g, SkinEntry s, int x, int y, int w, int h, double scale,
                          boolean animate) {
        SkinRenderer.Texture t = s.texture();
        if (t == null) {
            centered(g, "?", x + w / 2, y + h / 2 - 4, MUTED);
            return;
        }
        int[] runs;
        if (animate) {
            double yaw = (System.currentTimeMillis() % 6000L) * 360.0 / 6000.0;
            runs = SkinRenderer.runs(SkinRenderer.render(t, w, h, scale, yaw, 10), w, h);
        } else {
            if (s.cardRuns == null) {
                s.cardRuns = SkinRenderer.runs(SkinRenderer.render(t, w, h, scale, -28, 10), w, h);
            }
            runs = s.cardRuns;
        }
        drawRuns(g, runs, x, y);
    }

    private static void drawRuns(GuiGraphicsExtractor g, int[] runs, int ox, int oy) {
        for (int i = 0; i < runs.length; i += 4) {
            g.fill(ox + runs[i], oy + runs[i + 2], ox + runs[i + 1], oy + runs[i + 2] + 1, runs[i + 3]);
        }
    }

    private void drawRightPanel(GuiGraphicsExtractor g, int mx, int my) {
        g.fill(rpX, rpY, rpX + RIGHT_W, rpY + rpH, CARD);

        if (selected < 0 || selected >= skins.size()) {
            g.text(this.font, "Bir skin sec", rpX + 6, rpY + 8, MUTED, true);
            return;
        }
        SkinEntry s = skins.get(selected);
        int innerW = RIGHT_W - 8;

        if (editing) {
            g.fill(rpX + 4, rpY + 4, rpX + 4 + innerW, rpY + 18, INPUT_BG);
            outline(g, rpX + 4, rpY + 4, innerW, 14, editError != null ? ERROR : ACCENT);
            String shown = editBuf.toString();
            while (shown.length() > 1 && this.font.width(shown) > innerW - 10) {
                shown = shown.substring(1);
            }
            boolean caret = (System.currentTimeMillis() / 500L) % 2 == 0;
            g.text(this.font, shown + (caret ? "_" : ""), rpX + 7, rpY + 7, TEXT, true);
            if (editError != null) {
                g.text(this.font, DUPLICATE_L1, rpX + 4, rpY + 21, ERROR, true);
                g.text(this.font, DUPLICATE_L2, rpX + 4, rpY + 30, ERROR, true);
            } else {
                g.text(this.font, "Soldan harf sec", rpX + 4, rpY + 21, MUTED, true);
            }
        } else {
            boolean hover = inside(mx, my, rpX + 4, rpY + 4, innerW, 12);
            String name = fit(displayName(selected), innerW);
            g.text(this.font, name, rpX + 4, rpY + 6, hover ? ACCENT : TEXT, true);
            if (hover) {
                int nw = this.font.width(name);
                g.fill(rpX + 4, rpY + 15, rpX + 4 + nw, rpY + 16, ACCENT);
            }
        }

        int pvX = rpX + 4;
        int pvY = rpY + (editing && editError != null ? 42 : 32);
        int pvW = innerW;
        int pvH = Math.max(20, btn0Y() - 4 - pvY);
        g.fill(pvX, pvY, pvX + pvW, pvY + pvH, SIDEBAR);
        SkinRenderer.Texture t = s.texture();
        if (t != null) {
            double scale = Math.min(pvW / 22.0, pvH / 36.0);
            double yaw = (System.currentTimeMillis() % 8000L) * 360.0 / 8000.0;
            int[] runs = SkinRenderer.runs(SkinRenderer.render(t, pvW, pvH, scale, yaw, 10), pvW, pvH);
            drawRuns(g, runs, pvX, pvY);
        } else {
            centered(g, "Skin okunamadi", pvX + pvW / 2, pvY + pvH / 2 - 4, MUTED);
        }

        int bw = RIGHT_W - 12;
        button(g, rpX + 6, btn0Y(), bw, 16, s.slim ? "Model: Slim" : "Model: Classic",
                inside(mx, my, rpX + 6, btn0Y(), bw, 16), HEADER, CARD_HOVER);
        if (editing) {
            int half = (bw - 4) / 2;
            button(g, rpX + 6, btn1Y(), half, 16, "Kaydet",
                    inside(mx, my, rpX + 6, btn1Y(), half, 16), ACCENT, ACCENT_HOVER);
            button(g, rpX + 6 + half + 4, btn1Y(), half, 16, "Iptal",
                    inside(mx, my, rpX + 6 + half + 4, btn1Y(), half, 16), HEADER, CARD_HOVER);
        } else {
            button(g, rpX + 6, btn1Y(), bw, 16, "Yeniden Adlandir",
                    inside(mx, my, rpX + 6, btn1Y(), bw, 16), HEADER, CARD_HOVER);
        }
        button(g, rpX + 6, btn2Y(), bw, 16, "Uygula",
                inside(mx, my, rpX + 6, btn2Y(), bw, 16), ACCENT, ACCENT_HOVER);
    }

    // ---------- Girdiler ----------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        layout();
        double mx = event.x();
        double my = event.y();

        if (inside(mx, my, px + pw - 22, py, 22, HEADER_H)) {
            onClose();
            return true;
        }

        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, px + 6, py + HEADER_H + 8 + i * 24, SIDE_W - 12, 20)) {
                tab = i;
                editing = false;
                return true;
            }
        }
        if (tab != 0) return super.mouseClicked(event, doubleClick);

        if (editing) {
            if (keyboardClick(mx, my)) return true;
        } else {
            int first = scroll * cols;
            int last = Math.min(skins.size(), first + cols * rowsVisible);
            for (int i = first; i < last; i++) {
                int c = (i - first) % cols;
                int r = (i - first) / cols;
                int x = gridX + c * (CARD_SIZE + GAP);
                int y = gridY + r * (CARD_SIZE + GAP);
                if (inside(mx, my, x, y, CARD_SIZE, CARD_SIZE)) {
                    selected = i;
                    return true;
                }
            }
        }

        if (selected >= 0 && selected < skins.size()) {
            int innerW = RIGHT_W - 8;
            int bw = RIGHT_W - 12;

            if (inside(mx, my, rpX + 6, btn0Y(), bw, 16)) {
                toggleModel();
                return true;
            }

            if (editing) {
                int half = (bw - 4) / 2;
                if (inside(mx, my, rpX + 6, btn1Y(), half, 16)) {
                    flushPendingKey();
                    commitEdit();
                    return true;
                }
                if (inside(mx, my, rpX + 6 + half + 4, btn1Y(), half, 16)) {
                    editing = false;
                    editError = null;
                    pendingKey = -1;
                    return true;
                }
            } else {
                if (inside(mx, my, rpX + 4, rpY + 4, innerW, 12)
                        || inside(mx, my, rpX + 6, btn1Y(), bw, 16)) {
                    startEdit();
                    return true;
                }
            }

            if (inside(mx, my, rpX + 6, btn2Y(), bw, 16)) {
                SkinEntry sk = skins.get(selected);
                boolean ok = OrbitSkinManager.apply(sk.path, sk.slim);
                if (this.minecraft != null && this.minecraft.player != null) {
                    this.minecraft.player.sendSystemMessage(
                            Component.literal(ok
                                    ? "Orbit: skin uygulandi"
                                    : "Orbit: skin yuklenemedi (64x64 PNG olmali)"));
                }
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (editing) {
            int key = event.key();
            if (key == 256) {
                editing = false;
                editError = null;
                pendingKey = -1;
            } else if (key == 257 || key == 335) {
                flushPendingKey();
                commitEdit();
            } else if (key == 259) {
                flushPendingKey();
                backspace();
            } else if (isPrintableKey(key)) {
                flushPendingKey();
                pendingKey = key;
                pendingShift = (event.modifiers() & 1) != 0;
                pendingAt = System.currentTimeMillis();
            }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (editing) {
            lastCharAt = System.currentTimeMillis();
            pendingKey = -1;
            insertCp(event.codepoint());
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= (int) Math.signum(scrollY);
        layout();
        return true;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
	}
