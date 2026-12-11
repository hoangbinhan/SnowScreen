package com.hoangbinhan.snowscreen.service.holiday

import kotlin.random.Random

/**
 * Height map of snow gathering at the bottom of the screen. Pure Kotlin so it can be unit tested.
 *
 * Snow is deposited as small grains at random columns, slides down when a slope gets too steep,
 * slows down as it nears [maxHeight], and melts very slowly so the pile keeps "breathing".
 * All heights are in pixels.
 */
class SnowPileModel(
    columnCount: Int,
    private val columnWidth: Float,
    val maxHeight: Float,
    private val random: Random = Random(7)
) {
    val heights = FloatArray(columnCount.coerceAtLeast(2))
    val size: Int get() = heights.size

    /** Fraction of the slope (height difference / column width) above which snow slides to the neighbour. */
    private val maxSlope = 0.55f

    /**
     * @param dt seconds since the last step.
     * @param rate pile growth in px per second for an empty column (before the slow-down near the top).
     * @param meltRate px per second removed everywhere.
     */
    fun step(dt: Float, rate: Float, meltRate: Float) {
        if (dt <= 0f) return
        val grain = maxHeight * 0.02f
        // One grain spreads over 5 columns with total weight 2.4 (1 + 0.5 + 0.5 + 0.2 + 0.2).
        val perGrain = grain * 2.4f
        // Expected total volume this frame, spread over random grains.
        val expected = rate * dt * heights.size / perGrain
        var grains = expected.toInt()
        if (random.nextFloat() < expected - grains) grains++
        repeat(grains) { deposit(random.nextInt(heights.size), grain) }

        relax()

        if (meltRate > 0f) {
            val melt = meltRate * dt
            for (i in heights.indices) {
                heights[i] = (heights[i] - melt).coerceAtLeast(0f)
            }
        }
    }

    private fun deposit(index: Int, amount: Float) {
        // Grains land less often where the pile is already high, so it levels out under the cap.
        val room = 1f - heights[index] / maxHeight
        if (room <= 0f) return
        val a = amount * room
        add(index, a)
        add(index - 1, a * 0.5f)
        add(index + 1, a * 0.5f)
        add(index - 2, a * 0.2f)
        add(index + 2, a * 0.2f)
    }

    private fun add(index: Int, amount: Float) {
        if (index < 0 || index >= heights.size) return
        heights[index] = (heights[index] + amount).coerceAtMost(maxHeight)
    }

    /** One avalanche pass in each direction. */
    private fun relax() {
        val limit = maxSlope * columnWidth
        for (i in 0 until heights.size - 1) slide(i, i + 1, limit)
        for (i in heights.size - 1 downTo 1) slide(i, i - 1, limit)
    }

    private fun slide(from: Int, to: Int, limit: Float) {
        val diff = heights[from] - heights[to]
        if (diff > limit) {
            val move = (diff - limit) * 0.5f
            heights[from] -= move
            heights[to] += move
        }
    }

    fun clear() {
        heights.fill(0f)
    }

    fun maxCurrentHeight(): Float = heights.maxOrNull() ?: 0f
}
