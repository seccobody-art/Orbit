package dev.orbit;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public final class SkinsPage implements OrbitPage {

    private static final int BTN_W = 130;
    private static final int BTN_H = 18;

    @Override
    public String id() {
        return "skins";
    }

    @Override
    public String title() {
        return "Skinler";
    }

    @Override
    public String[] planned() {
        return new String[0];
    }

    @Override
    public boolean ready() {
        return true;
    }

    @Override
    public void render(OrbitMenuScreen screen, GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my) {
        screen.text(g, "Skin Yoneticisi", x, y, -1);
        screen.text(g, "Sec, adlandir, model ayarla, uygula.", x, y + 14, -7697760);
        boolean hover = OrbitMenuScreen.inside(mx, my, x, y + 34, BTN_W, BTN_H);
        screen.button(g, x, y + 34, BTN_W, BTN_H, "Ac", hover);
    }

    @Override
    public boolean mouseClicked(OrbitMenuScreen screen, double mx, double my, int x, int y, int w, int h) {
        if (OrbitMenuScreen.inside(mx, my, x, y + 34, BTN_W, BTN_H)) {
            screen.open(new OrbitSkinScreen(Component.literal("Orbit Skinler"), screen));
            return true;
        }
        return false;
    }
}
