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

class SensorSensitivityTest {

    @Test
    fun `TC-SENS-01 default 50 percent maps to camera 15 percent and audio margin 200 RMS`() {
        assertEquals(15f, SensorSensitivity.motionThresholdPercent(50), 0.001f)
        assertEquals(200f, SensorSensitivity.audioMarginRms(50), 0.001f)
    }

    @Test
    fun `TC-SENS-02 maximum sensitivity gives lowest thresholds`() {
        assertEquals(1f, SensorSensitivity.motionThresholdPercent(100), 0.001f)
        assertEquals(5f, SensorSensitivity.audioMarginRms(100), 0.001f)
    }

    @Test
    fun `TC-SENS-03 minimum sensitivity gives highest thresholds`() {
        assertEquals(30f, SensorSensitivity.motionThresholdPercent(0), 0.001f)
        assertEquals(400f, SensorSensitivity.audioMarginRms(0), 0.001f)
    }

    @Test
    fun `TC-SENS-04 values outside 0 to 100 are clamped`() {
        assertEquals(30f, SensorSensitivity.motionThresholdPercent(-20), 0.001f)
        assertEquals(1f, SensorSensitivity.motionThresholdPercent(250), 0.001f)
        assertEquals(400f, SensorSensitivity.audioMarginRms(-5), 0.001f)
        assertEquals(5f, SensorSensitivity.audioMarginRms(140), 0.001f)
    }

    @Test
    fun `TC-SENS-05 audio threshold adds margin to measured noise floor`() {
        assertEquals(220f, SensorSensitivity.audioThresholdRms(20f, 50), 0.001f)
        assertEquals(200f, SensorSensitivity.audioThresholdRms(-10f, 50), 0.001f)
    }

    @Test
    fun `TC-SENS-07 light threshold uses relative variation with 2 lux floor`() {
        assertEquals(0.20f, SensorSensitivity.lightChangeFraction(0), 0.001f)
        assertEquals(0.125f, SensorSensitivity.lightChangeFraction(50), 0.001f)
        assertEquals(0.05f, SensorSensitivity.lightChangeFraction(100), 0.001f)
        assertEquals(2f, SensorSensitivity.lightChangeThreshold(10f, 50), 0.001f)
        assertEquals(12.5f, SensorSensitivity.lightChangeThreshold(100f, 50), 0.001f)
        assertEquals(5f, SensorSensitivity.lightChangeThreshold(100f, 100), 0.001f)
        assertEquals(20f, SensorSensitivity.lightChangeThreshold(100f, 0), 0.001f)
    }

    @Test
    fun `TC-SENS-08 light sensitivity is clamped`() {
        assertEquals(0.20f, SensorSensitivity.lightChangeFraction(-10), 0.001f)
        assertEquals(0.05f, SensorSensitivity.lightChangeFraction(150), 0.001f)
    }

    @Test
    fun `TC-SENS-06 percent of threshold handles zero threshold`() {
        assertEquals(50f, SensorSensitivity.percentOfThreshold(10f, 20f), 0.001f)
        assertEquals(150f, SensorSensitivity.percentOfThreshold(30f, 20f), 0.001f)
        assertEquals(0f, SensorSensitivity.percentOfThreshold(10f, 0f), 0.001f)
    }
}
