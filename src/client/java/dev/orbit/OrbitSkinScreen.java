package dev.orbit;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class OrbitSkinScreen extends Screen {
	private final Screen parent;
	private final List<Path> skins = new ArrayList<>();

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

		int x = this.width / 2 - 100;
		int count = Math.min(skins.size(), 8);
		for (int i = 0; i < count; i++) {
			final String name = skins.get(i).getFileName().toString();
			Button button = Button.builder(Component.literal(name), btn -> {
				if (this.minecraft != null && this.minecraft.player != null) {
					this.minecraft.player.sendSystemMessage(Component.literal("Orbit: secilen skin " + name));
				}
			}).bounds(x, 40 + i * 24, 200, 20).build();
			this.addRenderableWidget(button);
		}

		Button close = Button.builder(Component.literal("Kapat"), btn -> this.onClose())
			.bounds(x, this.height - 30, 200, 20).build();
		this.addRenderableWidget(close);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.text(this.font, "Orbit Skin Yoneticisi", this.width / 2 - 60, 20, 0xFFFFFFFF, true);
		if (skins.isEmpty()) {
			graphics.text(this.font, "orbit/skins klasorune PNG skin at", this.width / 2 - 90, 60, 0xFFAAAAAA, true);
		}
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}
  }
