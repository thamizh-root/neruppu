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
import org.junit.Assert.assertNull
import org.junit.Test

class BatteryAlertTrackerTest {

    @Test
    fun `TC-BATT-01 triggers each crossed threshold once`() {
        val tracker = BatteryAlertTracker()

        assertNull(tracker.update(25, charging = false))
        assertEquals(20, tracker.update(20, charging = false))
        assertNull(tracker.update(18, charging = false))
        assertEquals(10, tracker.update(10, charging = false))
        assertNull(tracker.update(9, charging = false))
        assertEquals(5, tracker.update(5, charging = false))
        assertNull(tracker.update(4, charging = false))
    }

    @Test
    fun `TC-BATT-02 a larger drop reports the current threshold once`() {
        val tracker = BatteryAlertTracker()

        assertEquals(10, tracker.update(8, charging = false))
        assertNull(tracker.update(7, charging = false))
        assertEquals(5, tracker.update(5, charging = false))
    }

    @Test
    fun `TC-BATT-03 charging and rising above a threshold re-arm it`() {
        val tracker = BatteryAlertTracker()

        assertEquals(20, tracker.update(15, charging = false))
        assertNull(tracker.update(15, charging = true))
        assertEquals(20, tracker.update(15, charging = false))

        assertEquals(10, tracker.update(9, charging = false))
        assertNull(tracker.update(12, charging = false))
        assertEquals(10, tracker.update(9, charging = false))
    }

    @Test
    fun `TC-BATT-04 reset re-arms all thresholds`() {
        val tracker = BatteryAlertTracker()

        assertEquals(10, tracker.update(8, charging = false))
        tracker.reset()
        assertEquals(10, tracker.update(8, charging = false))
    }
}
