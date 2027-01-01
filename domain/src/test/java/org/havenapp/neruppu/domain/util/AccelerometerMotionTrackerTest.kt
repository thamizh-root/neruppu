/*
 * Copyright (C) 2026 thamizh-root
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.havenapp.neruppu.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccelerometerMotionTrackerTest {

    @Test
    fun `TC-ACC-TRACK-01 stationary stays at zero ratio`() {
        val tracker = AccelerometerMotionTracker()

        val state = tracker.update(0f, 1_000L)

        assertFalse(state.thresholdReached)
        assertEquals(0f, state.ratio, 0.0001f)
    }

    @Test
    fun `TC-ACC-TRACK-02 movement below threshold reports ratio without threshold reached`() {
        val tracker = AccelerometerMotionTracker()

        val state = tracker.update(1.5f, 1_000L)

        assertFalse(state.thresholdReached)
        assertEquals(0.5f, state.ratio, 0.0001f)
    }

    @Test
    fun `TC-ACC-TRACK-03 movement reaching threshold reports threshold reached at ratio one`() {
        val tracker = AccelerometerMotionTracker()

        val state = tracker.update(3f, 1_000L)

        assertTrue(state.thresholdReached)
        assertEquals(1f, state.ratio, 0.0001f)
    }

    @Test
    fun `TC-ACC-TRACK-04 threshold reached is held then decays and clears`() {
        val tracker = AccelerometerMotionTracker()
        val reached = tracker.update(4.5f, 1_000L)
        assertTrue(reached.thresholdReached)
        assertEquals(1.5f, reached.ratio, 0.0001f)

        val held = tracker.update(0f, 1_200L)
        assertTrue(held.thresholdReached)
        assertTrue(held.ratio < reached.ratio)

        val cleared = tracker.update(0f, 2_100L)
        assertFalse(cleared.thresholdReached)
        assertTrue(cleared.ratio < held.ratio)
    }

    @Test
    fun `TC-ACC-TRACK-05 reset clears ratio and threshold state`() {
        val tracker = AccelerometerMotionTracker()
        tracker.update(3f, 1_000L)

        tracker.reset()
        val state = tracker.update(0f, 1_100L)

        assertEquals(0f, state.ratio, 0.0001f)
        assertFalse(state.thresholdReached)
    }
}
