package dev.luisf.minimap.debug;

import dev.luisf.minimap.MinimapClient;
import dev.luisf.minimap.screen.MinimapScreen;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

/**
 * Development aid, off unless the JVM runs with {@code -Dminimap.selftest=true} (set by the
 * {@code runProductionClient} task). Once in a world it saves the minimap texture and screenshots
 * of the HUD and of the expanded map under {@code screenshots/}, then closes the game.
 */
public final class SelfTest {
	private static final boolean ENABLED = Boolean.getBoolean("minimap.selftest");
	private static int ticksInWorld;

	private SelfTest() {}

	public static void tick(Minecraft client) {
		if (!ENABLED || client.level == null || client.player == null) {
			return;
		}
		ticksInWorld++;
		File dir = new File(client.gameDirectory, "screenshots");
		switch (ticksInWorld) {
			case 200 -> {
				dir.mkdirs();
				try {
					MinimapClient.miniTexture().pixels().writeToFile(new File(dir, "selftest-minimap-texture.png"));
				} catch (Exception e) {
					MinimapClient.LOGGER.error("[Minimap] self-test texture dump failed", e);
				}
				Screenshot.grab(client, false);
			}
			case 220 -> client.gui.setScreen(new MinimapScreen(null));
			case 300 -> Screenshot.grab(client, false);
			case 320 -> client.stop();
			default -> {}
		}
	}
}
