package dev.orbit;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class OrbitSkinScreen extends Screen {
	private static final int BG = 0xF0121218;
	private static final int HEADER = 0xFF1A1A24;
	private static final int SIDEBAR = 0xFF16161E;
	private static final int CARD = 0xFF22222E;
	private static final int CARD_HOVER = 0xFF2C2C3C;
	private static final int ACCENT = 0xFF5B8CFF;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int MUTED = 0xFF8A8AA0;

	private static final int HEADER_H = 22;
	private static final int SIDE_W = 84;
	private static final int RIGHT_W = 112;
	private static final int CARD_W = 74;
	private static final int CARD_H = 40;
	private static final int GAP = 6;
	private static final String[] TABS = {"Skinler", "Emote", "Sosyal"};

	private final Screen parent;
	private final List<Path> skins = new ArrayList<>();
	private int selected = -1;
	private int scroll = 0;
	private int tab = 0;

	private int px, py, pw, ph;
	private int gridX, gridY, gridW, cols, rowsVisible;

	public OrbitSkinScreen(Component title, Screen parent) {
		super(title);
		this.parent = parent;
	}

	@Override
	protected void init() {
		skins.clear();
		try {
			Path dir = FabricLoader.getInstance().getGameDir().resolve("orbit").resolve("skins");
			Files.createDirectories(dir);
			try (Stream<Path> files = Files.list(dir)) {
				files.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png"))
					.sorted()
					.forEach(skins::add);
			}
		} catch (IOException e) {
			OrbitClient.LOGGER.error("Skin klasoru okunamadi", e);
		}
	}

	private void layout() {
		pw = Math.min(this.width - 16, 470);
		ph = Math.min(this.height - 16, 260);
		px = (this.width - pw) / 2;
		py = (this.height - ph) / 2;
		gridX = px + SIDE_W + 8;
		gridY = py + HEADER_H + 8;
		gridW = pw - SIDE_W - RIGHT_W - 24;
		cols = Math.max(1, (gridW + GAP) / (CARD_W + GAP));
		rowsVisible = Math.max(1, (ph - HEADER_H - 16 + GAP) / (CARD_H + GAP));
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

	private String skinName(int i) {
		String n = skins.get(i).getFileName().toString();
		return n.substring(0, n.length() - 4);
	}

	private boolean isSlim(int i) {
		return skinName(i).toLowerCase().endsWith("_slim");
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		layout();

		g.fill(px, py, px + pw, py + ph, BG);
		g.fill(px, py, px + pw, py + HEADER_H, HEADER);
		g.fill(px, py + HEADER_H, px + pw, py + HEADER_H + 1, ACCENT);
		g.text(this.font, "Orbit", px + 10, py + 7, ACCENT, true);
		g.text(this.font, "Skin Yoneticisi", px + 48, py + 7, MUTED, true);
		g.text(this.font, "X", px + pw - 14, py + 7, TEXT, true);

		g.fill(px, py + HEADER_H + 1, px + SIDE_W, py + ph, SIDEBAR);
		for (int t = 0; t < TABS.length; t++) {
			int ty = py + HEADER_H + 8 + t * 24;
			boolean active = t == tab;
			boolean hover = inside(mouseX, mouseY, px + 6, ty, SIDE_W - 12, 20);
			if (active) {
				g.fill(px + 6, ty, px + SIDE_W - 6, ty + 20, CARD_HOVER);
				g.fill(px + 6, ty, px + 9, ty + 20, ACCENT);
			} else if (hover) {
				g.fill(px + 6, ty, px + SIDE_W - 6, ty + 20, CARD);
			}
			g.text(this.font, TABS[t], px + 16, ty + 6, active ? TEXT : MUTED, true);
		}

		if (tab != 0) {
			g.text(this.font, "Yakinda", gridX, gridY + 4, MUTED, true);
			return;
		}

		if (skins.isEmpty()) {
			g.text(this.font, "orbit/skins klasorune PNG skin at", gridX, gridY + 4, MUTED, true);
		}

		int totalRows = (skins.size() + cols - 1) / cols;
		scroll = Math.max(0, Math.min(scroll, Math.max(0, totalRows - rowsVisible)));
		for (int i = 0; i < skins.size(); i++) {
			int row = i / cols - scroll;
			if (row < 0 || row >= rowsVisible) continue;
			int cx = gridX + (i % cols) * (CARD_W + GAP);
			int cy = gridY + row * (CARD_H + GAP);
			boolean hover = inside(mouseX, mouseY, cx, cy, CARD_W, CARD_H);
			g.fill(cx, cy, cx + CARD_W, cy + CARD_H, hover ? CARD_HOVER : CARD);
			if (i == selected) outline(g, cx, cy, CARD_W, CARD_H, ACCENT);

			String name = skinName(i);
			int color = 0xFF000000 | (((name.hashCode() & 0x7F7F7F)) + 0x404040);
			g.fill(cx + 6, cy + 8, cx + 30, cy + 32, color);
			g.text(this.font, name.substring(0, 1).toUpperCase(), cx + 15, cy + 16, TEXT, true);

			String label = name;
			while (this.font.width(label) > CARD_W - 40 && label.length() > 1) {
				label = label.substring(0, label.length() - 1);
			}
			g.text(this.font, label, cx + 35, cy + 16, TEXT, true);
		}

		int rx = px + pw - RIGHT_W - 8;
		g.fill(rx, gridY, rx + RIGHT_W, py + ph - 8, CARD);
		if (selected >= 0 && selected < skins.size()) {
			String name = skinName(selected);
			String label = name;
			while (this.font.width(label) > RIGHT_W - 16 && label.length() > 1) {
				label = label.substring(0, label.length() - 1);
			}
			g.text(this.font, label, rx + 8, gridY + 8, TEXT, true);
			g.text(this.font, isSlim(selected) ? "Model: Slim" : "Model: Classic", rx + 8, gridY + 22, MUTED, true);

			int by = py + ph - 8 - 30;
			boolean hover = inside(mouseX, mouseY, rx + 8, by, RIGHT_W - 16, 20);
			g.fill(rx + 8, by, rx + RIGHT_W - 8, by + 20, hover ? 0xFF7AA2FF : ACCENT);
			g.text(this.font, "Uygula", rx + 8 + (RIGHT_W - 16 - this.font.width("Uygula")) / 2, by + 6, TEXT, true);
		} else {
			g.text(this.font, "Bir skin sec", rx + 8, gridY + 8, MUTED, true);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		layout();
		double mx = event.x();
		double my = event.y();

		if (inside(mx, my, px + pw - 20, py, 20, HEADER_H)) {
			this.onClose();
			return true;
		}
		for (int t = 0; t < TABS.length; t++) {
			if (inside(mx, my, px + 6, py + HEADER_H + 8 + t * 24, SIDE_W - 12, 20)) {
				tab = t;
				return true;
			}
		}
		if (tab != 0) return super.mouseClicked(event, doubleClick);

		for (int i = 0; i < skins.size(); i++) {
			int row = i / cols - scroll;
			if (row < 0 || row >= rowsVisible) continue;
			int cx = gridX + (i % cols) * (CARD_W + GAP);
			int cy = gridY + row * (CARD_H + GAP);
			if (inside(mx, my, cx, cy, CARD_W, CARD_H)) {
				selected = i;
				return true;
			}
		}

		int rx = px + pw - RIGHT_W - 8;
		int by = py + ph - 8 - 30;
		if (selected >= 0 && inside(mx, my, rx + 8, by, RIGHT_W - 16, 20)) {
			if (this.minecraft != null && this.minecraft.player != null) {
				this.minecraft.player.sendSystemMessage(Component.literal("Orbit: secilen skin " + skinName(selected)));
			}
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		scroll -= (int) Math.signum(scrollY);
		return true;
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}
			}
