package com.multiverse.continuity

import com.multiverse.continuity.core.model.FractionalSortCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FractionalSortCalculatorTest {

    @Test
    fun `between inserts 84_5 strictly between 84_0 and 85_0`() {
        val midpoint = FractionalSortCalculator.between(84.0, 85.0)
        assertEquals(84.5, midpoint, 1e-9)
    }

    @Test
    fun `repeated fractional drag insertions remain strictly ordered without collisions`() {
        var upper = 84.0
        val lower = 85.0
        for (i in 1..20) {
            val mid = FractionalSortCalculator.between(upper, lower)
            assertTrue("Expected $mid > $upper", mid > upper)
            assertTrue("Expected $mid < $lower", mid < lower)
            upper = mid
        }
    }

    @Test
    fun `afterAnchor partitions gap cleanly for multi-item sync batches`() {
        val anchors = listOf(100.0, 110.0, 120.0)
        val firstInsert = FractionalSortCalculator.afterAnchor(100.0, anchors, offsetIndex = 0)
        val secondInsert = FractionalSortCalculator.afterAnchor(100.0, anchors, offsetIndex = 1)

        assertTrue(firstInsert > 100.0 && firstInsert < 110.0)
        assertTrue(secondInsert > firstInsert && secondInsert < 110.0)
    }
}
