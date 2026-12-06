package dev.luisf.minimap.cache;

import dev.luisf.minimap.MinimapClient;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.MapColor;

/**
 * Topmost block colour and height of every column of each loaded chunk, keyed by
 * {@link ChunkPos#pack()}, plus the queue of chunks waiting to be scanned. Client thread only.
 *
 * <p>The scan is incremental: a chunk is read one column at a time within a small time budget
 * per tick, so opening the world never stalls the client.
 */
public final class MinimapCache {
	/** Colours and heights of one chunk: index {@code (z & 15) * 16 + (x & 15)}. */
	public static final class ChunkData {
		public final int[] colors = new int[256];
		public final int[] heights = new int[256];
		public boolean scanned;
		/** Layer this chunk was scanned for: {@link #SURFACE} or the cave start height. */
		public int layer = SURFACE;
	}

	/** Layer value for the normal top-down view (topmost block of each column). */
	public static final int SURFACE = Integer.MIN_VALUE;
	/** Colour of solid rock around the player's level in cave mode. */
	public static final int WALL_COLOR = 0xFF161616;
	/** Colour of a drop deeper than {@link #FLOOR_DEPTH} in cave mode. */
	public static final int VOID_COLOR = 0xFF05050C;
	/** Solid blocks allowed above an opening before the column counts as wall. */
	private static final int WALL_DEPTH = 3;
	/** How far below the opening the floor is searched in cave mode. */
	private static final int FLOOR_DEPTH = 24;

	private final Long2ObjectOpenHashMap<ChunkData> chunks = new Long2ObjectOpenHashMap<>();
	/** Every chunk the client has loaded, tracked even while indexing is off. */
	private final LongOpenHashSet loadedChunks = new LongOpenHashSet();
	private final LongLinkedOpenHashSet pending = new LongLinkedOpenHashSet();
	private boolean indexing = true;
	private int layer = SURFACE;
	private long version;

	public void onChunkLoad(long chunkKey) {
		loadedChunks.add(chunkKey);
		if (indexing) {
			// A chunk can be resent: drop the old data and scan again.
			if (chunks.remove(chunkKey) != null) {
				version++;
			}
			pending.add(chunkKey);
		}
	}

	public void onChunkUnload(long chunkKey) {
		loadedChunks.remove(chunkKey);
		pending.remove(chunkKey);
		if (chunks.remove(chunkKey) != null) {
			version++;
		}
	}

	/** Forgets everything, including which chunks are loaded (world change, disconnect). */
	public void clear() {
		loadedChunks.clear();
		dropData();
	}

	/** Marks a loaded chunk for a new scan (a block changed). */
	public void markDirty(BlockPos pos) {
		long key = ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4);
		if (loadedChunks.contains(key) && chunks.containsKey(key)) {
			pending.add(key);
		}
	}

	public boolean hasPending() {
		return !pending.isEmpty();
	}

	/** Removes and returns the pending chunk closest to the given chunk, or {@code null}. */
	public Long pollNearest(int chunkX, int chunkZ) {
		long best = 0;
		long bestDistance = Long.MAX_VALUE;
		for (LongIterator it = pending.iterator(); it.hasNext(); ) {
			long key = it.nextLong();
			long dx = ChunkPos.getX(key) - chunkX;
			long dz = ChunkPos.getZ(key) - chunkZ;
			long distance = dx * dx + dz * dz;
			if (distance < bestDistance) {
				bestDistance = distance;
				best = key;
			}
		}
		if (bestDistance == Long.MAX_VALUE) {
			return null;
		}
		pending.remove(best);
		return best;
	}

	/** The scanned data of a chunk, or {@code null} if it is not loaded or not scanned yet. */
	public ChunkData data(long chunkKey) {
		return chunks.get(chunkKey);
	}

	/** Starts a fresh (empty) entry for a chunk about to be scanned and returns it. */
	public ChunkData beginChunk(long chunkKey) {
		ChunkData data = new ChunkData();
		if (chunks.put(chunkKey, data) != null) {
			version++;
		}
		return data;
	}

	/** Increases whenever the scanned colours change. */
	public long version() {
		return version;
	}

	/** Current layer: {@link #SURFACE} or the height the cave scan starts at (player's head). */
	public int layer() {
		return layer;
	}

	/**
	 * Switches between the surface and a cave layer. Loaded chunks are queued for a new scan; their
	 * old colours stay visible until the new scan replaces them (nearest chunks first).
	 */
	public void setLayer(int newLayer) {
		if (newLayer == layer) {
			return;
		}
		layer = newLayer;
		if (indexing) {
			pending.addAll(loadedChunks);
		}
		version++;
	}

	public boolean isIndexing() {
		return indexing;
	}

	/** Number of loaded chunks tracked by the cache (for debug logging). */
	public int loadedChunksCount() {
		return loadedChunks.size();
	}

	public void setIndexing(boolean indexing) {
		this.indexing = indexing;
		if (!indexing) {
			dropData();
		}
	}

	/**
	 * Reads the topmost non-air block of every column of a chunk. Called on the client thread
	 * with the chunk already loaded.
	 */
	public void scanChunk(ClientLevel level, Minecraft client, long chunkKey) {
		ChunkData data = beginChunk(chunkKey);
		LevelChunk chunk = level.getChunk(ChunkPos.getX(chunkKey), ChunkPos.getZ(chunkKey));
		if (chunk == null) {
			data.scanned = true;
			return;
		}

		LevelChunkSection[] sections = chunk.getSections();
		int minY = chunk.getMinY();
		int maxY = minY + (sections.length << 4) - 1;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		data.layer = layer;

		for (int localZ = 0; localZ < 16; localZ++) {
			for (int localX = 0; localX < 16; localX++) {
				int worldX = (ChunkPos.getX(chunkKey) << 4) + localX;
				int worldZ = (ChunkPos.getZ(chunkKey) << 4) + localZ;
				int index = localZ * 16 + localX;
				int startY = layer == SURFACE ? maxY : Math.min(layer, maxY);

				if (layer != SURFACE) {
					// Cave view: look for an opening near the player's head, then for its floor.
					int openY = Integer.MIN_VALUE;
					for (int y = startY; y >= startY - WALL_DEPTH && y >= minY; y--) {
						if (isOpen(level, sections, minY, localX, y, localZ, pos.set(worldX, y, worldZ))) {
							openY = y;
							break;
						}
					}
					if (openY == Integer.MIN_VALUE) {
						data.colors[index] = WALL_COLOR;
						data.heights[index] = startY;
						continue;
					}
					startY = openY;
				}

				int bottom = layer == SURFACE ? minY : Math.max(minY, startY - FLOOR_DEPTH);
				int topY = Integer.MIN_VALUE;
				BlockState top = null;
				for (int y = startY; y >= bottom; y--) {
					LevelChunkSection section = sections[(y - minY) >> 4];
					if (section.hasOnlyAir()) {
						y = minY + (((y - minY) >> 4) << 4); // skip to the bottom of this section
						continue;
					}
					BlockState state = section.getBlockState(localX, (y - minY) & 15, localZ);
					if (!isOpen(level, state, pos.set(worldX, y, worldZ))) {
						top = state;
						topY = y;
						break;
					}
				}
				if (top == null) {
					if (layer != SURFACE) {
						data.colors[index] = VOID_COLOR;
						data.heights[index] = bottom;
					}
					continue;
				}

				pos.set(worldX, topY, worldZ);
				data.colors[index] = colorOf(level, client, top, pos);
				data.heights[index] = topY;
			}
		}
		data.scanned = true;
		version++;
	}

	/** Air and blocks with no map colour (torches, glass, rails...) are seen through. */
	private static boolean isOpen(ClientLevel level, BlockState state, BlockPos pos) {
		return state.isAir() || (state.getFluidState().isEmpty() && state.getMapColor(level, pos) == MapColor.NONE);
	}

	private static boolean isOpen(ClientLevel level, LevelChunkSection[] sections, int minY, int localX, int y,
			int localZ, BlockPos pos) {
		LevelChunkSection section = sections[(y - minY) >> 4];
		return section.hasOnlyAir() || isOpen(level, section.getBlockState(localX, (y - minY) & 15, localZ), pos);
	}

	/** Colour of the top face of a block: biome tint when the block has one, map colour otherwise. */
	private static int colorOf(ClientLevel level, Minecraft client,
			BlockState state, BlockPos.MutableBlockPos pos) {
		if (state.getFluidState().is(FluidTags.WATER)) {
			return ARGB.opaque(BiomeColors.getAverageWaterColor(level, pos));
		}

		MapColor mapColor = state.getMapColor(level, pos);
		int argb = mapColor.calculateARGBColor(MapColor.Brightness.NORMAL);
		BlockTintSource tint = client.getBlockColors().getTintSource(state, 0);
		if (tint != null) {
			int tinted = tint.colorInWorld(state, level, pos);
			if (tinted != -1 && (tinted & 0xFF000000) != 0) {
				return tinted;
			}
		}
		return argb;
	}

	private void dropData() {
		if (!chunks.isEmpty()) {
			version++;
		}
		chunks.clear();
		pending.clear();
	}

	/** Called by the client tick to scan pending chunks within a time budget. */
	public void scanPending(ClientLevel level, Minecraft client, int chunkX, int chunkZ, long budgetNanos) {
		long deadline = System.nanoTime() + budgetNanos;
		while (hasPending() && System.nanoTime() < deadline) {
			Long key = pollNearest(chunkX, chunkZ);
			if (key == null) {
				return;
			}
			MinimapClient.safely("chunk scan", () -> scanChunk(level, client, key));
		}
	}
}
