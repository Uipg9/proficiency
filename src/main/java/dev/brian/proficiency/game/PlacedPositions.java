package dev.brian.proficiency.game;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.stream.LongStream;

/**
 * Mutable set of packed BlockPos longs a player placed (or lava+water made) in one chunk. O(1) add/remove, so big
 * builds never slow placement down. Plain stone-type blocks stop being tracked once a chunk holds
 * {@link #COMMON_CAP} entries (bounds save size); valuable blocks (ores, logs, melons...) are always tracked.
 * Callers must mark the chunk unsaved after a change.
 */
public final class PlacedPositions {
	public static final int COMMON_CAP = 4096;

	private final LongOpenHashSet set;

	public PlacedPositions() {
		this.set = new LongOpenHashSet();
	}

	private PlacedPositions(long[] values) {
		this.set = new LongOpenHashSet(values);
	}

	public static PlacedPositions of(LongStream values) {
		return new PlacedPositions(values.toArray());
	}

	public LongStream stream() {
		return LongStream.of(set.toLongArray());
	}

	public boolean contains(long pos) {
		return set.contains(pos);
	}

	/** Returns true if the set changed. */
	public boolean add(long pos, boolean valuable) {
		if (!valuable && set.size() >= COMMON_CAP && !set.contains(pos)) {
			return false;
		}
		return set.add(pos);
	}

	/** Returns true if pos was in the set. */
	public boolean remove(long pos) {
		return set.remove(pos);
	}

	public int size() {
		return set.size();
	}

	public boolean isEmpty() {
		return set.isEmpty();
	}
}
