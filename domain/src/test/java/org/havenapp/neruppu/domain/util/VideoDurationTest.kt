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

class VideoDurationTest {

    @Test
    fun `TC-VID-01 default duration and presets`() {
        assertEquals(10, VideoDuration.DEFAULT_SECONDS)
        assertEquals(listOf(5, 10, 20, 30), VideoDuration.PRESETS_SECONDS)
    }

    @Test
    fun `TC-VID-02 sanitizes unknown values to default`() {
        assertEquals(10, VideoDuration.sanitize(42))
        assertEquals(30, VideoDuration.sanitize(30))
    }

    @Test
    fun `TC-VID-03 converts seconds to milliseconds`() {
        assertEquals(5_000L, VideoDuration.durationMs(5))
        assertEquals(30_000L, VideoDuration.durationMs(30))
    }

    @Test
    fun `TC-VID-04 labels and estimated file sizes`() {
        assertEquals("5 s", VideoDuration.label(5))
        assertEquals("~1.0 MB", VideoDuration.estimatedSizeLabel(5))
        assertEquals("~2.0 MB", VideoDuration.estimatedSizeLabel(10))
        assertEquals("~4.1 MB", VideoDuration.estimatedSizeLabel(20))
        assertEquals("~6.1 MB", VideoDuration.estimatedSizeLabel(30))
    }
}
