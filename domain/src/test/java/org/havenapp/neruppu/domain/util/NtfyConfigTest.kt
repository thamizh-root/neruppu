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

class NtfyConfigTest {
    @Test
    fun `TC-NTFY-01 server URL normalization`() {
        assertEquals("https://ntfy.sh", NtfyConfig.normalizeServerUrl("https://ntfy.sh/").getOrThrow())
        assertEquals("https://ntfy.sh", NtfyConfig.normalizeServerUrl(" ntfy.sh ").getOrThrow())
        assertEquals("https://example.com/ntfy", NtfyConfig.normalizeServerUrl("https://example.com/ntfy/").getOrThrow())
        assertEquals(NtfyConfig.DEFAULT_SERVER_URL, NtfyConfig.normalizeServerUrl("").getOrThrow())
    }

    @Test
    fun `TC-NTFY-02 rejects non HTTPS and invalid servers`() {
        assertTrue(NtfyConfig.normalizeServerUrl("http://ntfy.sh").isFailure)
        assertTrue(NtfyConfig.normalizeServerUrl("ftp://ntfy.sh").isFailure)
        assertTrue(NtfyConfig.normalizeServerUrl("https://").isFailure)
        assertTrue(NtfyConfig.normalizeServerUrl("https://ntfy.sh/?x=1").isFailure)
    }

    @Test
    fun `TC-NTFY-03 topic validation`() {
        assertTrue(NtfyConfig.isValidTopic("my-topic_123"))
        assertTrue(NtfyConfig.isValidTopic("a".repeat(64)))
        assertFalse(NtfyConfig.isValidTopic("a".repeat(65)))
        assertFalse(NtfyConfig.isValidTopic(""))
        assertFalse(NtfyConfig.isValidTopic("bad topic"))
        assertFalse(NtfyConfig.isValidTopic("topic!"))
    }
}
