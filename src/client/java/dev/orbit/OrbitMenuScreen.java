package dev.orbit;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class OrbitMenuScreen extends Screen {

    private static final int BG = -267251176;
    private static final int HEADER = -15066588;
    private static final int SIDEBAR = -15329762;
    private static final int CARD = -14540242;
    private static final int CARD_HOVER = -13882308;
    private static final int ACCENT = -10777345;
    private static final int ACCENT_HOVER = -8740097;
    private static final int TEXT = -1;
    private static final int MUTED = -7697760;

    private static final int HEADER_H = 22;
    private static final int SIDE_W = 84;
    private static final int TAB_H = 18;

    private final Screen parent;
    private int group = 0;
    private int sub = 0;

    private int px, py, pw, ph;
    private int itemH, cx, cy, cw, bodyY, bodyH;

    public OrbitMenuScreen(Component title, Screen parent) {
        super(title);
        this.parent = parent;
    }

    // ---------- Sayfalarin kullandigi yardimcilar ----------

    public void open(Screen next) {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(next);
        }
    }

    public void text(GuiGraphicsExtractor g, String s, int x, int y, int color) {
        g.text(this.font, s, x, y, color, true);
    }

    public int textWidth(String s) {
        return this.font.width(s);
    }

    public void button(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean hover) {
        g.fill(x, y, x + w, y + h, hover ? ACCENT_HOVER : ACCENT);
        g.text(this.font, label, x + (w - this.font.width(label)) / 2, y + (h - 8) / 2, TEXT, true);
    }

    public static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---------- Yerlesim ----------

    private void layout() {
        pw = Math.min(width - 16, 470);
        ph = Math.min(height - 16, 260);
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        int groups = OrbitMenuData.GROUPS.size();
        itemH = Math.max(14, Math.min(22, (ph - HEADER_H - 12) / groups));

        cx = px + SIDE_W + 8;
        cy = py + HEADER_H + 8;
        cw = pw - SIDE_W - 16;
        bodyY = cy + TAB_H + 4;
        bodyH = py + ph - bodyY - 8;

        if (group < 0 || group >= groups) group = 0;
        int pages = OrbitMenuData.GROUPS.get(group).pages().size();
        if (sub < 0 || sub >= pages) sub = 0;
    }

    private String fit(String s, int maxW) {
        if (this.font.width(s) <= maxW) return s;
        String cut = s;
        while (cut.length() > 1 && this.font.width(cut + "..") > maxW) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut + "..";
    }

    // ---------- Cizim ----------

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractRenderState(g, mx, my, delta);
        layout();

        g.fill(px, py, px + pw, py + ph, BG);
        g.fill(px, py, px + pw, py + HEADER_H, HEADER);
        g.fill(px, py + HEADER_H, px + pw, py + HEADER_H + 1, ACCENT);
        g.text(this.font, "Orbit", px + 10, py + 7, ACCENT, true);
        g.text(this.font, "Menu", px + 48, py + 7, MUTED, true);
        g.text(this.font, "X", px + pw - 14, py + 7, TEXT, true);

        g.fill(px, py + HEADER_H + 1, px + SIDE_W, py + ph, SIDEBAR);
        List<OrbitMenuData.Group> groups = OrbitMenuData.GROUPS;
        for (int i = 0; i < groups.size(); i++) {
            int ty = py + HEADER_H + 6 + i * itemH;
            boolean active = i == group;
            boolean hover = inside(mx, my, px + 6, ty, SIDE_W - 12, itemH - 2);
            if (active) {
                g.fill(px + 6, ty, px + SIDE_W - 6, ty + itemH - 2, CARD_HOVER);
                g.fill(px + 6, ty, px + 9, ty + itemH - 2, ACCENT);
            } else if (hover) {
                g.fill(px + 6, ty, px + SIDE_W - 6, ty + itemH - 2, CARD);
            }
            g.text(this.font, fit(groups.get(i).name(), SIDE_W - 28), px + 14, ty + (itemH - 2 - 8) / 2,
                    active ? TEXT : MUTED, true);
        }

        List<OrbitPage> pages = groups.get(group).pages();
        int n = pages.size();
        int tabW = cw / n;
        for (int i = 0; i < n; i++) {
            int x = cx + i * tabW;
            boolean active = i == sub;
            boolean hover = inside(mx, my, x, cy, tabW - 2, TAB_H);
            g.fill(x, cy, x + tabW - 2, cy + TAB_H, active ? ACCENT : (hover ? CARD_HOVER : CARD));
            String label = fit(pages.get(i).title(), tabW - 8);
            g.text(this.font, label, x + (tabW - 2 - this.font.width(label)) / 2, cy + (TAB_H - 8) / 2, TEXT, true);
        }

        g.fill(cx, bodyY, cx + cw, bodyY + bodyH, CARD);
        OrbitPage page = pages.get(sub);
        if (page.ready()) {
            page.render(this, g, cx + 6, bodyY + 6, cw - 12, bodyH - 12, mx, my);
        } else {
            drawSoon(g, page, cx + 6, bodyY + 6, cw - 12, bodyH - 12);
        }
    }

    private void drawSoon(GuiGraphicsExtractor g, OrbitPage page, int x, int y, int w, int h) {
        g.text(this.font, page.title(), x, y, TEXT, true);

        String badge = "YAKINDA";
        int bw = this.font.width(badge) + 8;
        g.fill(x + w - bw, y - 2, x + w, y + 10, ACCENT);
        g.text(this.font, badge, x + w - bw + 4, y, TEXT, true);
        g.fill(x, y + 13, x + w, y + 14, CARD_HOVER);

        String[] f = page.planned();
        int cols = w >= 220 ? 2 : 1;
        int colW = w / cols;
        int rows = Math.max(1, (h - 22) / 11);
        int capacity = rows * cols;
        int shown = f.length <= capacity ? f.length : capacity - 1;

        for (int i = 0; i < shown; i++) {
            int c = i / rows;
            int r = i % rows;
            g.text(this.font, fit("- " + f[i], colW - 6), x + c * colW, y + 20 + r * 11, MUTED, true);
        }
        if (shown < f.length) {
            int c = shown / rows;
            int r = shown % rows;
            g.text(this.font, "+" + (f.length - shown) + " daha", x + c * colW, y + 20 + r * 11, ACCENT, true);
        }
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

        List<OrbitMenuData.Group> groups = OrbitMenuData.GROUPS;
        for (int i = 0; i < groups.size(); i++) {
            int ty = py + HEADER_H + 6 + i * itemH;
            if (inside(mx, my, px + 6, ty, SIDE_W - 12, itemH - 2)) {
                group = i;
                sub = 0;
                return true;
            }
        }

        List<OrbitPage> pages = groups.get(group).pages();
        int n = pages.size();
        int tabW = cw / n;
        for (int i = 0; i < n; i++) {
            if (inside(mx, my, cx + i * tabW, cy, tabW - 2, TAB_H)) {
                sub = i;
                return true;
            }
        }

        OrbitPage page = pages.get(sub);
        if (page.ready() && page.mouseClicked(this, mx, my, cx + 6, bodyY + 6, cw - 12, bodyH - 12)) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
          }
