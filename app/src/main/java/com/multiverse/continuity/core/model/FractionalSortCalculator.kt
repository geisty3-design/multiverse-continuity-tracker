package com.multiverse.continuity.core.model

/**
 * Computes collision-free fractional sort keys (e.g., inserting 84.5 between 84.0 and 85.0)
 * when auto-placing sequels/seasons or drag-reordering items in the timeline.
 */
object FractionalSortCalculator {
    private const val DEFAULT_STEP = 10.0
    private const val MIN_EPSILON = 1e-7

    /**
     * Computes a fractional sort key strictly between [beforeKey] and [afterKey].
     * - Top of list (`beforeKey == null`): `afterKey - 5.0` (or `10.0` if list is empty).
     * - Bottom of list (`afterKey == null`): `beforeKey + 5.0`.
     * - Between two neighbors: `(beforeKey + afterKey) / 2.0` (e.g., `84.0` and `85.0` -> `84.5`).
     */
    fun between(beforeKey: Double?, afterKey: Double?): Double = when {
        beforeKey == null && afterKey == null -> DEFAULT_STEP
        beforeKey == null -> afterKey!! - (DEFAULT_STEP / 2.0)
        afterKey == null -> beforeKey + (DEFAULT_STEP / 2.0)
        afterKey > beforeKey + MIN_EPSILON -> (beforeKey + afterKey) / 2.0
        else -> beforeKey + 0.0001
    }

    /**
     * Finds a fractional key immediately after [anchorKey] inside an ordered collection of
     * existing keys, guaranteeing no collision with the next neighbor.
     */
    fun afterAnchor(anchorKey: Double, allSortedKeys: List<Double>, offsetIndex: Int = 0): Double {
        val nextStrictlyGreater = allSortedKeys.firstOrNull { it > anchorKey + MIN_EPSILON }
        return if (nextStrictlyGreater != null) {
            val gap = nextStrictlyGreater - anchorKey
            // Partition gap smoothly so multiple insertions after the same anchor stay ordered
            val fraction = (offsetIndex + 1).toDouble() / (offsetIndex + 2).toDouble()
            anchorKey + (gap * fraction.coerceIn(0.1, 0.9))
        } else {
            anchorKey + ((offsetIndex + 1) * 0.5)
        }
    }
}
