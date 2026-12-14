package com.quintanillasoftware.anil.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementsTest {
    @Test fun idsAreUniqueAndInOrder() {
        assertEquals(Achievements.ALL.indices.toList(), Achievements.ALL.map { it.id })
    }

    @Test fun newPlayerHasNone() {
        assertTrue(Achievements.unlocked(Achievements.Stats()).isEmpty())
    }

    @Test fun progressIsRetroactive() {
        val s = Achievements.Stats(reached = 61, levelsWon = 61, perfect = 12, bestStreak = 8, dailies = 9)
        val u = Achievements.unlocked(s)
        assertTrue(0 in u && 1 in u && 2 in u && 5 in u && 9 in u && 10 in u)
        assertFalse(3 in u || 6 in u || 11 in u)
        assertEquals(50, Achievements.ALL[6].goal)
        assertEquals(12, Achievements.ALL[6].progress(s))
    }

    @Test fun dailyNumberStartsOnLaunchDay() {
        assertEquals(1, Achievements.dailyNumber(20261208))
        assertEquals(6, Achievements.dailyNumber(20261213))
        assertEquals(25, Achievements.dailyNumber(20270101))
    }

    @Test fun emojiGridHasOneSquarePerCell() {
        val g = Achievements.emojiGrid(listOf(0, 1, 2, 3), 2)
        assertEquals("⬜🟦\n🟪⬛", g)
    }
}
