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
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class NtfyTopicGeneratorTest {
    @Test
    fun `TC-NTFY-GEN-01 generates NERUPPU_ followed by four random BIP39 words`() {
        val generator = NtfyTopicGenerator(Random(42))

        val topic = generator.generate()

        assertTrue(topic.startsWith("NERUPPU_"))
        val randomWords = topic.removePrefix("NERUPPU_").split("-")
        assertEquals(4, randomWords.size)
        assertTrue(randomWords.all { it.matches(Regex("[a-z]+")) })
        assertTrue(NtfyConfig.isValidTopic(topic))
    }

    @Test
    fun `TC-NTFY-GEN-02 is deterministic with a supplied random source`() {
        assertEquals(
            NtfyTopicGenerator(Random(7)).generate(),
            NtfyTopicGenerator(Random(7)).generate()
        )
    }

    @Test
    fun `TC-NTFY-GEN-03 generates valid topics repeatedly`() {
        val generator = NtfyTopicGenerator()
        repeat(20) {
            assertTrue(NtfyConfig.isValidTopic(generator.generate()))
        }
    }
}
