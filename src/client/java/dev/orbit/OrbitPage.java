package dev.orbit;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public interface OrbitPage {
    String id();
    String title();
    String[] planned();

    default boolean ready() {
        return false;
    }

    default void render(OrbitMenuScreen screen, GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my) {
    }

    default boolean mouseClicked(OrbitMenuScreen screen, double mx, double my, int x, int y, int w, int h) {
        return false;
    }
}
