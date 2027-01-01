/*
 * Copyright (C) 2026 thamizh-root
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.havenapp.neruppu.ui.features.settings

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.havenapp.neruppu.domain.model.AlertTarget
import org.havenapp.neruppu.domain.repository.AlertTargetRepository
import org.havenapp.neruppu.domain.repository.SensorRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class IntegrationsViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `TC-INT-VM-01 exposes latest real upload failure per target`() = runTest(testDispatcher) {
        val sensorRepository = mockk<SensorRepository>(relaxed = true)
        every { sensorRepository.observeLatestUploadError(AlertTarget.TELEGRAM) } returns
            flowOf("Text upload failed: HTTP 500")
        every { sensorRepository.observeLatestUploadError(AlertTarget.MATRIX) } returns flowOf(null)
        every { sensorRepository.observeLatestUploadError(AlertTarget.NTFY) } returns flowOf(null)
        val targetRepository = object : AlertTargetRepository {
            override val activeTarget: AlertTarget = AlertTarget.TELEGRAM
            override fun setActiveTarget(target: AlertTarget) {}
            override fun clearActiveTarget() {}
        }

        val viewModel = IntegrationsViewModel(targetRepository, sensorRepository)

        assertEquals("Text upload failed: HTTP 500", viewModel.uploadErrors.value[AlertTarget.TELEGRAM])
        assertNull(viewModel.uploadErrors.value[AlertTarget.MATRIX])
    }

    @Test
    fun `TC-INT-VM-02 activates only saved and validated integrations on close`() {
        assertTrue(shouldActivateIntegrationOnClose(true, TestStatus(success = true)))
        assertFalse(shouldActivateIntegrationOnClose(false, TestStatus(success = true)))
        assertFalse(shouldActivateIntegrationOnClose(true, TestStatus(success = false)))
        assertFalse(shouldActivateIntegrationOnClose(true, null))
    }
}
