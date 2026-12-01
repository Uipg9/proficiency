package dev.brian.proficiency.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class XpCurveTest {
	@Test
	void osrsTableAtScaleOne() {
		XpCurve c = new XpCurve(99, 1.0);
		assertEquals(0, c.xpForLevel(1));
		assertEquals(83, c.xpForLevel(2));
		assertEquals(1154, c.xpForLevel(10));
		assertEquals(101333, c.xpForLevel(50));
		assertEquals(13034431, c.xpForLevel(99));
		assertEquals(13034431, c.maxXp());
	}

	@Test
	void defaultScale() {
		XpCurve c = new XpCurve(50, 0.1);
		assertEquals(8, c.xpForLevel(2));
		assertEquals(784, c.xpForLevel(25));
		assertEquals(10133, c.xpForLevel(50));
		assertEquals(10133, c.maxXp());
		assertEquals(50, c.maxLevel());
	}

	@Test
	void strictlyIncreasing() {
		for (XpCurve c : new XpCurve[] {new XpCurve(50, 0.1), new XpCurve(99, 1.0)}) {
			for (int l = 2; l <= c.maxLevel(); l++) {
				assertTrue(c.xpForLevel(l) > c.xpForLevel(l - 1), "level " + l);
			}
		}
	}

	@Test
	void levelForRoundTripsAtBoundaries() {
		XpCurve c = new XpCurve(50, 0.1);
		for (int l = 2; l <= c.maxLevel(); l++) {
			long xp = c.xpForLevel(l);
			assertEquals(l, c.levelFor(xp), "at boundary " + l);
			assertEquals(l - 1, c.levelFor(xp - 1), "below boundary " + l);
		}
	}

	@Test
	void levelForClamps() {
		XpCurve c = new XpCurve(50, 0.1);
		assertEquals(1, c.levelFor(-5));
		assertEquals(1, c.levelFor(0));
		assertEquals(50, c.levelFor(Long.MAX_VALUE));
	}

	@Test
	void progressAndXpToNext() {
		XpCurve c = new XpCurve(50, 0.1);
		assertEquals(0.0, c.progressToNext(0), 1e-9);
		assertEquals(8, c.xpToNext(0));
		assertEquals(0.5, c.progressToNext(4), 1e-9);
		assertEquals(4, c.xpToNext(4));
		assertEquals(1.0, c.progressToNext(c.maxXp()), 1e-9);
		assertEquals(0, c.xpToNext(c.maxXp()));
		assertEquals(1.0, c.progressToNext(c.maxXp() + 1000), 1e-9);
		assertEquals(0, c.xpToNext(c.maxXp() + 1000));
	}
}
