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

package org.havenapp.neruppu.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsPhoneNumberTest {

    @Test
    fun `TC-SMS-01 normalizes international and local numbers`() {
        assertEquals("+33612345678", SmsPhoneNumber.normalize("+33 6 12 34 56 78"))
        assertEquals("0612345678", SmsPhoneNumber.normalize("06.12.34.56.78"))
    }

    @Test
    fun `TC-SMS-02 validates international and local numbers`() {
        assertTrue(SmsPhoneNumber.isValid("+33612345678"))
        assertTrue(SmsPhoneNumber.isValid("0612345678"))
        assertFalse(SmsPhoneNumber.isValid(""))
        assertFalse(SmsPhoneNumber.isValid("abc"))
        assertFalse(SmsPhoneNumber.isValid("+123"))
    }
}
