package dev.orbit;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OrbitClient implements ClientModInitializer {
	public static final String MOD_ID = "orbit";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		LOGGER.info("Orbit yuklendi!");
	}
}
