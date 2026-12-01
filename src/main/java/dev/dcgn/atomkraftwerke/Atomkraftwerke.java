package dev.dcgn.atomkraftwerke;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Atomkraftwerke implements ModInitializer {
	public static final String MOD_ID = "atomkraftwerke";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Atomkraftwerke initialisiert");
	}
}
