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
import org.junit.Test

class HeartbeatIntervalTest {

    @Test
    fun `TC-HB-01 normalize accepts options and falls back to one hour`() {
        assertEquals(30, HeartbeatInterval.normalize(30))
        assertEquals(60, HeartbeatInterval.normalize(60))
        assertEquals(120, HeartbeatInterval.normalize(120))
        assertEquals(360, HeartbeatInterval.normalize(360))
        assertEquals(720, HeartbeatInterval.normalize(720))
        assertEquals(60, HeartbeatInterval.normalize(15))
    }

    @Test
    fun `TC-HB-02 labels match interval options`() {
        assertEquals("30 min", HeartbeatInterval.label(30))
        assertEquals("1 h", HeartbeatInterval.label(60))
        assertEquals("2 h", HeartbeatInterval.label(120))
        assertEquals("6 h", HeartbeatInterval.label(360))
        assertEquals("12 h", HeartbeatInterval.label(720))
    }
}
