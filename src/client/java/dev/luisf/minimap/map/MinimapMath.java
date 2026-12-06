package dev.luisf.minimap.map;

/**
 * Pure coordinate and colour math for the minimap. No Minecraft dependencies, so it can be
 * unit-tested.
 *
 * <p>Minecraft's yaw convention: 0° looks at +Z (south), 90° at −X (west), ±180° at −Z
 * (north), −90° at +X (east).
 */
public final class MinimapMath {
	private MinimapMath() {}

	public static int clamp(int value, int min, int max) {
		return Math.clamp(value, min, max);
	}

	public static double clamp(double value, double min, double max) {
		return Math.clamp(value, min, max);
	}

	/** Angle in (−180°, 180°]. */
	public static double wrapDegrees(double degrees) {
		double wrapped = degrees % 360.0;
		if (wrapped <= -180.0) {
			wrapped += 360.0;
		} else if (wrapped > 180.0) {
			wrapped -= 360.0;
		}
		return wrapped;
	}

	/** Yaw that looks from the origin towards the offset {@code (dx, dz)}. */
	public static double yawTowards(double dx, double dz) {
		return Math.toDegrees(Math.atan2(-dx, dz));
	}

	/**
	 * Where a target appears relative to where the player is looking: negative = to the left,
	 * positive = to the right, in degrees.
	 */
	public static double relativeAngle(double playerYaw, double dx, double dz) {
		return wrapDegrees(yawTowards(dx, dz) - playerYaw);
	}

	/**
	 * World offset, in blocks, for a point of the map given in "screen" units where +x is to
	 * the right and +y is down, relative to the centre of the map.
	 *
	 * @param rotate when false, north (−Z) is up and east (+X) is right, as on a paper map
	 */
	public static double[] worldOffset(double screenX, double screenY, double yawDegrees, boolean rotate) {
		if (!rotate) {
			return new double[] {screenX, screenY};
		}
		double yaw = Math.toRadians(yawDegrees);
		double sin = Math.sin(yaw);
		double cos = Math.cos(yaw);
		// forward = (−sin, cos); right = (−cos, −sin); up on screen is −screenY.
		double dx = -cos * screenX + sin * screenY;
		double dz = -sin * screenX - cos * screenY;
		return new double[] {dx, dz};
	}

	/**
	 * Inverse of {@link #worldOffset}: screen offset (+x right, +y down) of a world offset
	 * {@code (dx, dz)} from the map centre.
	 */
	public static double[] screenOffset(double dx, double dz, double yawDegrees, boolean rotate) {
		if (!rotate) {
			return new double[] {dx, dz};
		}
		double yaw = Math.toRadians(yawDegrees);
		double sin = Math.sin(yaw);
		double cos = Math.cos(yaw);
		return new double[] {-cos * dx - sin * dz, sin * dx - cos * dz};
	}

	/**
	 * Brightness factor from the block height: higher ground is brighter, lower ground is
	 * darker. {@code seaLevel} keeps the scale stable across dimensions.
	 */
	public static float heightShade(int height, int seaLevel) {
		return (float) clamp(1.0 + (height - seaLevel) * 0.006, 0.70, 1.30);
	}

	/**
	 * Brightness factor for cave floors: {@code 1} at the player's feet, darker for each block
	 * below, slightly brighter for raised ground.
	 */
	public static float caveShade(int height, int feetY) {
		return (float) clamp(1.0 + (height - feetY) * 0.04, 0.35, 1.15);
	}

	/** Multiplies the RGB channels of {@code argb} by {@code factor}, keeping the alpha. */
	public static int scaleRgb(int argb, float factor) {
		int alpha = argb & 0xFF000000;
		int red = (int) Math.clamp(((argb >> 16) & 0xFF) * factor, 0, 255);
		int green = (int) Math.clamp(((argb >> 8) & 0xFF) * factor, 0, 255);
		int blue = (int) Math.clamp((argb & 0xFF) * factor, 0, 255);
		return alpha | (red << 16) | (green << 8) | blue;
	}

	/** Clamps a zoom expressed as blocks per pixel. */
	public static double clampBlocksPerPixel(double blocksPerPixel, double min, double max) {
		return clamp(blocksPerPixel, min, max);
	}

	/** Largest share of the shorter screen side the corner minimap may take. */
	public static final double HUD_MAX_SCREEN_SHARE = 0.25;
	/** Smallest corner minimap, in GUI pixels. */
	public static final int HUD_MIN_SIZE = 32;
	/** Half the width of the vanilla hotbar plus a small gap. */
	public static final int HOTBAR_HALF_WIDTH = 95;
	/** Height of the hotbar plus the health, food, armour and XP rows above it. */
	public static final int HOTBAR_STACK_HEIGHT = 52;

	/**
	 * Size and bottom edge of the corner minimap, in GUI pixels, so it fits any window and GUI
	 * scale: at most the configured size and {@link #HUD_MAX_SCREEN_SHARE} of the shorter side,
	 * beside the hotbar when there is room, otherwise lifted above it.
	 *
	 * @return {@code {size, bottom}}
	 */
	public static int[] hudLayout(int guiWidth, int guiHeight, int configuredSize, int margin) {
		int byScreen = (int) Math.floor(Math.min(guiWidth, guiHeight) * HUD_MAX_SCREEN_SHARE);
		int size = Math.max(HUD_MIN_SIZE, Math.min(configuredSize, byScreen));
		int besideHotbar = guiWidth - margin - (guiWidth / 2 + HOTBAR_HALF_WIDTH);
		int bottom = guiHeight - margin;
		if (besideHotbar < size) {
			if (besideHotbar >= HUD_MIN_SIZE * 3 / 2) {
				size = besideHotbar;
			} else {
				bottom = guiHeight - HOTBAR_STACK_HEIGHT - margin;
				// Keep room for the coordinates line above the map.
				size = Math.max(HUD_MIN_SIZE, Math.min(size, bottom - 14));
			}
		}
		return new int[] {size, bottom};
	}

	/** Formats a coordinate for the HUD. */
	public static String coordinate(int value) {
		return Integer.toString(value);
	}
}
