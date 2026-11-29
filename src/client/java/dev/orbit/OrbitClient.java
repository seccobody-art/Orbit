package dev.orbit;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OrbitClient implements ClientModInitializer {
	public static final String MOD_ID = "orbit";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
		Identifier.fromNamespaceAndPath(MOD_ID, "main")
	);

	private static KeyMapping openSkinsKey;

	@Override
	public void onInitializeClient() {
		openSkinsKey = KeyMappingHelper.registerKeyMapping(
			new KeyMapping(
				"key.orbit.open_skins",
				InputConstants.Type.KEYSYM,
				InputConstants.KEY_K,
				CATEGORY
			)
		);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openSkinsKey.consumeClick()) {
				if (client.player != null && client.screen == null) {
					client.setScreen(new OrbitSkinScreen(Component.literal("Orbit Skins"), null));
				}
			}
		});

		LOGGER.info("Orbit yuklendi!");
	}
}
