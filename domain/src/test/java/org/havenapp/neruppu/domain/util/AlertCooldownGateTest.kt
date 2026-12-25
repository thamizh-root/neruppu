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

class AlertCooldownGateTest {

    @Test
    fun `TC-COOL-01 first event is accepted and events inside cooldown are rejected`() {
        val gate = AlertCooldownGate()

        assertTrue(gate.tryAcquire(1_000L, 30_000L))
        assertFalse(gate.tryAcquire(1_001L, 30_000L))
        assertFalse(gate.tryAcquire(30_999L, 30_000L))
    }

    @Test
    fun `TC-COOL-02 event at exact cooldown boundary is accepted`() {
        val gate = AlertCooldownGate()

        assertTrue(gate.tryAcquire(0L, 30_000L))
        assertTrue(gate.tryAcquire(30_000L, 30_000L))
    }

    @Test
    fun `TC-COOL-03 cooldown duration is read on every call`() {
        val gate = AlertCooldownGate()

        assertTrue(gate.tryAcquire(0L, 60_000L))
        assertTrue(gate.tryAcquire(15_000L, 15_000L))
    }

    @Test
    fun `TC-COOL-04 reset allows immediate trigger`() {
        val gate = AlertCooldownGate()

        assertTrue(gate.tryAcquire(0L, 30_000L))
        assertFalse(gate.tryAcquire(5_000L, 30_000L))
        gate.reset()
        assertTrue(gate.tryAcquire(5_001L, 30_000L))
    }

    @Test
    fun `TC-COOL-05 remaining time counts down and resets`() {
        val gate = AlertCooldownGate()

        assertEquals(0L, gate.remainingMillis(1_000L, 30_000L))
        assertTrue(gate.tryAcquire(1_000L, 30_000L))
        assertEquals(30_000L, gate.remainingMillis(1_000L, 30_000L))
        assertEquals(12_000L, gate.remainingMillis(19_000L, 30_000L))
        assertEquals(0L, gate.remainingMillis(31_000L, 30_000L))
        gate.reset()
        assertEquals(0L, gate.remainingMillis(5_000L, 30_000L))
    }
}
