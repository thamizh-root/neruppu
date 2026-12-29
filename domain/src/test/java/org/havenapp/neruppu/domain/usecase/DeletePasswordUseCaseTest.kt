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

package org.havenapp.neruppu.domain.usecase

import org.havenapp.neruppu.domain.repository.DeletePasswordRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeletePasswordUseCaseTest {

    @Test
    fun `TC-PWD-01 setPassword rejects blank password`() {
        val repository = FakeDeletePasswordRepository()
        val useCase = DeletePasswordUseCase(repository)

        val result = useCase.setPassword(" ", " ")

        assertTrue(result is DeletePasswordResult.Error)
        assertEquals("Password cannot be empty.", (result as DeletePasswordResult.Error).message)
        assertFalse(repository.setPasswordCalled)
    }

    @Test
    fun `TC-PWD-02 setPassword rejects mismatched confirmation`() {
        val repository = FakeDeletePasswordRepository()
        val useCase = DeletePasswordUseCase(repository)

        val result = useCase.setPassword("1234", "5678")

        assertTrue(result is DeletePasswordResult.Error)
        assertEquals("Passwords do not match.", (result as DeletePasswordResult.Error).message)
        assertFalse(repository.setPasswordCalled)
    }

    @Test
    fun `TC-PWD-03 setPassword saves valid password`() {
        val repository = FakeDeletePasswordRepository()
        val useCase = DeletePasswordUseCase(repository)

        val result = useCase.setPassword("1234", "1234")

        assertTrue(result is DeletePasswordResult.Success)
        assertTrue(repository.setPasswordCalled)
        assertEquals("1234", repository.savedPassword)
    }

    @Test
    fun `TC-PWD-04 changePassword rejects when no password is configured`() {
        val repository = FakeDeletePasswordRepository(configured = false)
        val useCase = DeletePasswordUseCase(repository)

        val result = useCase.changePassword("old", "1234", "1234")

        assertTrue(result is DeletePasswordResult.Error)
        assertEquals("Delete password is not configured.", (result as DeletePasswordResult.Error).message)
        assertFalse(repository.setPasswordCalled)
    }

    @Test
    fun `TC-PWD-05 changePassword rejects incorrect current password`() {
        val repository = FakeDeletePasswordRepository(configured = true, verifyResult = false)
        val useCase = DeletePasswordUseCase(repository)

        val result = useCase.changePassword("wrong", "new", "new")

        assertTrue(result is DeletePasswordResult.Error)
        assertEquals("Current password is incorrect.", (result as DeletePasswordResult.Error).message)
        assertFalse(repository.setPasswordCalled)
    }

    @Test
    fun `TC-PWD-06 changePassword saves valid password`() {
        val repository = FakeDeletePasswordRepository(configured = true)
        val useCase = DeletePasswordUseCase(repository)

        val result = useCase.changePassword("old", "1234", "1234")

        assertTrue(result is DeletePasswordResult.Success)
        assertTrue(repository.setPasswordCalled)
        assertEquals("1234", repository.savedPassword)
    }

    @Test
    fun `TC-PWD-07 removePassword rejects when no password is configured`() {
        val repository = FakeDeletePasswordRepository(configured = false)
        val useCase = DeletePasswordUseCase(repository)

        val result = useCase.removePassword("old")

        assertTrue(result is DeletePasswordResult.Error)
        assertEquals("Delete password is not configured.", (result as DeletePasswordResult.Error).message)
        assertFalse(repository.removePasswordCalled)
    }

    @Test
    fun `TC-PWD-08 removePassword rejects incorrect current password`() {
        val repository = FakeDeletePasswordRepository(configured = true, verifyResult = false)
        val useCase = DeletePasswordUseCase(repository)

        val result = useCase.removePassword("wrong")

        assertTrue(result is DeletePasswordResult.Error)
        assertEquals("Current password is incorrect.", (result as DeletePasswordResult.Error).message)
        assertFalse(repository.removePasswordCalled)
    }

    @Test
    fun `TC-PWD-09 removePassword removes configured password`() {
        val repository = FakeDeletePasswordRepository(configured = true)
        val useCase = DeletePasswordUseCase(repository)

        val result = useCase.removePassword("old")

        assertTrue(result is DeletePasswordResult.Success)
        assertTrue(repository.removePasswordCalled)
        assertEquals("old", repository.verifiedPassword)
    }

    @Test
    fun `TC-PWD-10 setPassword rejects non-digit password`() {
        val repository = FakeDeletePasswordRepository()
        val useCase = DeletePasswordUseCase(repository)

        val result = useCase.setPassword("12ab", "12ab")

        assertTrue(result is DeletePasswordResult.Error)
        assertEquals("Password must contain digits only.", (result as DeletePasswordResult.Error).message)
        assertFalse(repository.setPasswordCalled)
    }

    private class FakeDeletePasswordRepository(
        private val configured: Boolean = false,
        private val verifyResult: Boolean = true
    ) : DeletePasswordRepository {

        var setPasswordCalled = false
        var removePasswordCalled = false
        var savedPassword: String? = null
        var verifiedPassword: String? = null

        override fun hasPassword(): Boolean = configured

        override fun setPassword(password: String) {
            setPasswordCalled = true
            savedPassword = password
        }

        override fun verifyPassword(password: String): Boolean {
            verifiedPassword = password
            return verifyResult
        }

        override fun clearPassword() {
            hasPassword = false
        }

        override fun removePassword(oldPassword: String): Boolean {
            removePasswordCalled = true
            return verifyPassword(oldPassword)
        }
    }
}
