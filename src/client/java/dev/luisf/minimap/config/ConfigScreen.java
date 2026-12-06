package dev.luisf.minimap.config;

import dev.luisf.minimap.MinimapClient;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Config screen built from vanilla widgets. Changes apply when Save is pressed. */
public final class ConfigScreen extends Screen {
	private static final int TOP = 40;
	private static final int ROW = 22;
	private static final int WIDTH = 150;
	private static final int GAP = 8;

	private final Screen parent;
	private final MinimapConfig working;

	public ConfigScreen(Screen parent) {
		super(Component.translatable("minimap.config.title"));
		this.parent = parent;
		this.working = MinimapClient.config().copy();
	}

	@Override
	protected void init() {

		addRenderableWidget(withTooltip(new MiniRadiusSlider(colX(0), rowY(0), WIDTH, 20), "minimap.config.mini_radius.tooltip"));
		addRenderableWidget(withTooltip(new MiniSizeSlider(colX(1), rowY(1), WIDTH, 20), "minimap.config.mini_size.tooltip"));
		addRenderableWidget(withTooltip(CycleButton.onOffBuilder(working.rotate)
				.create(colX(2), rowY(2), WIDTH, 20, Component.translatable("minimap.config.rotate"), (button, value) -> working.rotate = value),
				"minimap.config.rotate.tooltip"));
		addRenderableWidget(withTooltip(CycleButton.<MinimapConfig.Shape>builder(
						shape -> Component.translatable("minimap.config.shape." + shape.name().toLowerCase(Locale.ROOT)),
						working.shape)
				.withValues(MinimapConfig.Shape.values())
				.create(colX(3), rowY(3), WIDTH, 20, Component.translatable("minimap.config.shape"), (button, value) -> working.shape = value),
				"minimap.config.shape.tooltip"));
		addRenderableWidget(withTooltip(new MapRadiusSlider(colX(4), rowY(4), WIDTH, 20), "minimap.config.map_radius.tooltip"));
		addRenderableWidget(withTooltip(CycleButton.onOffBuilder(working.showCoordinates)
				.create(colX(5), rowY(5), WIDTH, 20, Component.translatable("minimap.config.show_coordinates"), (button, value) -> working.showCoordinates = value),
				"minimap.config.show_coordinates.tooltip"));
		addRenderableWidget(withTooltip(CycleButton.onOffBuilder(working.showCompass)
				.create(colX(6), rowY(6), WIDTH, 20, Component.translatable("minimap.config.show_compass"), (button, value) -> working.showCompass = value),
				"minimap.config.show_compass.tooltip"));
		addRenderableWidget(withTooltip(CycleButton.onOffBuilder(working.showPlayers)
				.create(colX(7), rowY(7), WIDTH, 20, Component.translatable("minimap.config.show_players"), (button, value) -> working.showPlayers = value),
				"minimap.config.show_players.tooltip"));
		addRenderableWidget(withTooltip(CycleButton.onOffBuilder(working.showRespawn)
				.create(colX(8), rowY(8), WIDTH, 20, Component.translatable("minimap.config.show_respawn"), (button, value) -> working.showRespawn = value),
				"minimap.config.show_respawn.tooltip"));
		addRenderableWidget(withTooltip(CycleButton.onOffBuilder(working.allowMultiplayer)
				.create(colX(9), rowY(9), WIDTH, 20, Component.translatable("minimap.config.allow_multiplayer"), (button, value) -> working.allowMultiplayer = value),
				"minimap.config.allow_multiplayer.tooltip"));
		addRenderableWidget(withTooltip(CycleButton.<MinimapConfig.CaveMode>builder(
						mode -> Component.translatable("minimap.cave_mode." + mode.name().toLowerCase(Locale.ROOT)),
						working.cave)
				.withValues(MinimapConfig.CaveMode.values())
				.create(colX(10), rowY(10), WIDTH, 20, Component.translatable("minimap.config.cave_mode"), (button, value) -> working.cave = value),
				"minimap.config.cave_mode.tooltip"));

		addRenderableWidget(Button.builder(Component.translatable("minimap.config.save"), button -> save())
				.bounds(width / 2 - WIDTH - GAP / 2, height - 28, WIDTH, 20)
				.build());
		addRenderableWidget(Button.builder(Component.translatable("minimap.config.cancel"), button -> onClose())
				.bounds(width / 2 + GAP / 2, height - 28, WIDTH, 20)
				.build());
	}

	/** Options are laid out in two columns. */
	private int colX(int index) {
		return width / 2 - WIDTH - GAP / 2 + (index % 2) * (WIDTH + GAP);
	}

	private int rowY(int index) {
		return TOP + (index / 2) * ROW;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(font, title, width / 2, 12, 0xFFFFFFFF);
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}

	private void save() {
		working.normalize();
		MinimapClient.applyConfig(working);
		onClose();
	}

	private static <T extends net.minecraft.client.gui.components.AbstractWidget> T withTooltip(T widget, String key) {
		widget.setTooltip(Tooltip.create(Component.translatable(key)));
		return widget;
	}

	private final class MiniRadiusSlider extends AbstractSliderButton {
		private static final int RANGE = MinimapConfig.MAX_MINI_RADIUS - MinimapConfig.MIN_MINI_RADIUS;

		MiniRadiusSlider(int x, int y, int width, int height) {
			super(x, y, width, height, Component.empty(), (double) (working.miniRadius - MinimapConfig.MIN_MINI_RADIUS) / RANGE);
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			setMessage(Component.translatable("minimap.config.mini_radius", radius()));
		}

		@Override
		protected void applyValue() {
			working.miniRadius = radius();
		}

		private int radius() {
			return MinimapConfig.MIN_MINI_RADIUS + (int) Math.round(value * RANGE);
		}
	}

	private final class MiniSizeSlider extends AbstractSliderButton {
		private static final int RANGE = MinimapConfig.MAX_MINI_SIZE - MinimapConfig.MIN_MINI_SIZE;

		MiniSizeSlider(int x, int y, int width, int height) {
			super(x, y, width, height, Component.empty(), (double) (working.miniSize - MinimapConfig.MIN_MINI_SIZE) / RANGE);
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			setMessage(Component.translatable("minimap.config.mini_size", size()));
		}

		@Override
		protected void applyValue() {
			working.miniSize = size();
		}

		private int size() {
			return MinimapConfig.MIN_MINI_SIZE + (int) Math.round(value * RANGE);
		}
	}

	private final class MapRadiusSlider extends AbstractSliderButton {
		private static final int RANGE = MinimapConfig.MAX_MAP_RADIUS - MinimapConfig.MIN_MAP_RADIUS;

		MapRadiusSlider(int x, int y, int width, int height) {
			super(x, y, width, height, Component.empty(), (double) (working.mapRadius - MinimapConfig.MIN_MAP_RADIUS) / RANGE);
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			setMessage(Component.translatable("minimap.config.map_radius", radius()));
		}

		@Override
		protected void applyValue() {
			working.mapRadius = radius();
		}

		private int radius() {
			return MinimapConfig.MIN_MAP_RADIUS + (int) Math.round(value * RANGE);
		}
	}
}
