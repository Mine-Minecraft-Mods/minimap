package dev.luisf.minimap.debug;

import dev.luisf.minimap.MinimapClient;
import dev.luisf.minimap.config.ConfigScreen;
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
			case 190 -> {
				net.minecraft.core.BlockPos head = client.player.blockPosition().above();
				MinimapClient.LOGGER.info("[Minimap] self-test: head={} sky={} surface={} cave={}", head,
						client.level.getBrightness(net.minecraft.world.level.LightLayer.SKY, head),
						client.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
								head.getX(), head.getZ()), MinimapClient.isCaveView());
			}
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
			case 310 -> client.gui.setScreen(new ConfigScreen(null));
			case 330 -> Screenshot.grab(client, false);
			case 340 -> {
				client.gui.setScreen(null);
				// Hotkey path: AUTO -> ALWAYS -> NEVER (surface), then back to AUTO at the end.
				MinimapClient.LOGGER.info("[Minimap] self-test: cave view was {}", MinimapClient.isCaveView());
				MinimapClient.cycleCaveMode(client);
				MinimapClient.cycleCaveMode(client);
			}
			case 350 -> Screenshot.grab(client, false);
			case 420 -> {
				MinimapClient.LOGGER.info("[Minimap] self-test: cave view now {}", MinimapClient.isCaveView());
				Screenshot.grab(client, false);
			}
			case 430 -> client.gui.setScreen(new MinimapScreen(null));
			case 470 -> Screenshot.grab(client, false);
			case 480 -> {
				MinimapClient.cycleCaveMode(client);
				MinimapClient.LOGGER.info("[Minimap] self-test: mode back to {}", MinimapClient.config().cave);
				client.stop();
			}
			default -> {}
		}
	}
}
