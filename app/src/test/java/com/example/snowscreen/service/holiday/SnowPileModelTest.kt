package com.hoangbinhan.snowscreen.service.holiday

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SnowPileModelTest {

    private fun model() = SnowPileModel(
        columnCount = 120,
        columnWidth = 9f,
        maxHeight = 90f,
        random = Random(42)
    )

    @Test
    fun pileGrowsOverTime_andStaysUnderCap() {
        val pile = model()
        assertEquals(0f, pile.maxCurrentHeight(), 0f)

        repeat(60 * 60) { pile.step(dt = 1f / 60f, rate = 90f / 70f, meltRate = 0.2f) }

        assertTrue(pile.maxCurrentHeight() > 0f)
        pile.heights.forEach { h ->
            assertTrue(h >= 0f)
            assertTrue(h <= pile.maxHeight)
        }
    }

    @Test
    fun slopesStayGentle_afterLongRun() {
        val pile = model()
        repeat(60 * 120) { pile.step(dt = 1f / 60f, rate = 3f, meltRate = 0.2f) }

        // Avalanche passes keep neighbouring columns from forming tall spikes.
        for (i in 0 until pile.size - 1) {
            val diff = kotlin.math.abs(pile.heights[i] - pile.heights[i + 1])
            assertTrue("column $i slope $diff", diff <= 9f * 2f)
        }
    }

    @Test
    fun meltOnly_drainsToZero() {
        val pile = model()
        repeat(60 * 30) { pile.step(dt = 1f / 60f, rate = 3f, meltRate = 0f) }
        assertTrue(pile.maxCurrentHeight() > 0f)

        repeat(60 * 200) { pile.step(dt = 1f / 60f, rate = 0f, meltRate = 2f) }
        assertEquals(0f, pile.maxCurrentHeight(), 0f)
    }

    @Test
    fun clear_resetsAllColumns() {
        val pile = model()
        repeat(600) { pile.step(dt = 1f / 60f, rate = 5f, meltRate = 0f) }
        pile.clear()
        assertEquals(0f, pile.maxCurrentHeight(), 0f)
    }

    @Test
    fun zeroOrNegativeDt_changesNothing() {
        val pile = model()
        pile.step(dt = 0f, rate = 100f, meltRate = 0f)
        pile.step(dt = -1f, rate = 100f, meltRate = 0f)
        assertEquals(0f, pile.maxCurrentHeight(), 0f)
    }
}
