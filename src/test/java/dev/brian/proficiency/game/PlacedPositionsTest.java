package dev.brian.proficiency.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class PlacedPositionsTest {
	@Test
	void addContainsRemove() {
		PlacedPositions set = new PlacedPositions();
		assertTrue(set.add(42L, true));
		assertTrue(set.contains(42L));
		assertFalse(set.add(42L, true), "adding twice changes nothing");
		assertTrue(set.remove(42L));
		assertFalse(set.contains(42L));
		assertFalse(set.remove(42L));
		assertTrue(set.isEmpty());
	}

	@Test
	void commonBlocksStopAtCapValuableOnesDoNot() {
		PlacedPositions set = new PlacedPositions();
		for (long i = 0; i < PlacedPositions.COMMON_CAP; i++) {
			assertTrue(set.add(i, false));
		}
		assertFalse(set.add(-1L, false), "plain stone is no longer tracked once the chunk is full");
		assertTrue(set.add(-2L, true), "ores/logs are always tracked");
		assertEquals(PlacedPositions.COMMON_CAP + 1, set.size());
	}

	@Test
	void roundTripsThroughLongStream() {
		PlacedPositions set = PlacedPositions.of(LongStream.of(1L, -5L, 1L << 40));
		PlacedPositions copy = PlacedPositions.of(set.stream());
		assertEquals(3, copy.size());
		assertTrue(copy.contains(-5L) && copy.contains(1L << 40));
	}

	@Test
	void addIsConstantTimeForBigBuilds() {
		PlacedPositions set = new PlacedPositions();
		long start = System.nanoTime();
		for (long i = 0; i < 200_000; i++) {
			set.add(i, true);
		}
		long ms = (System.nanoTime() - start) / 1_000_000;
		assertTrue(ms < 2000, "200k placements took " + ms + " ms");
	}
}
