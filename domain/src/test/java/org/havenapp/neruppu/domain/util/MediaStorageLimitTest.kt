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

class MediaStorageLimitTest {

    @Test
    fun `TC-STL-01 default limit and presets are defined`() {
        assertEquals(500, MediaStorageLimit.DEFAULT_MB)
        assertEquals(listOf(250, 500, 1024, 2048), MediaStorageLimit.PRESETS_MB)
    }

    @Test
    fun `TC-STL-02 converts megabytes to bytes`() {
        assertEquals(500L * 1024L * 1024L, MediaStorageLimit.bytesFor(500))
        assertEquals(1024L * 1024L * 1024L, MediaStorageLimit.bytesFor(1024))
    }

    @Test
    fun `TC-STL-03 sanitizes unknown limit to default`() {
        assertEquals(500, MediaStorageLimit.sanitize(9999))
        assertEquals(250, MediaStorageLimit.sanitize(250))
    }

    @Test
    fun `TC-STL-04 formats preset labels`() {
        assertEquals("250 MB", MediaStorageLimit.label(250))
        assertEquals("500 MB", MediaStorageLimit.label(500))
        assertEquals("1 GB", MediaStorageLimit.label(1024))
        assertEquals("2 GB", MediaStorageLimit.label(2048))
    }
}
