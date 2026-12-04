package com.example

import com.example.auth.SessionManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionManagerTest {
    @Test
    fun verifyCredentials_acceptsExactAndCaseInsensitiveUsername() {
        assertTrue(SessionManager.verifyCredentials("Daisy", "daisy050491"))
        assertTrue(SessionManager.verifyCredentials("daisy", "daisy050491"))
        assertTrue(SessionManager.verifyCredentials("  DAISY  ", "daisy050491"))
    }

    @Test
    fun verifyCredentials_rejectsInvalidCredentials() {
        assertFalse(SessionManager.verifyCredentials("Daisy", "wrongpass"))
        assertFalse(SessionManager.verifyCredentials("Daisy", "DAISY050491"))
        assertFalse(SessionManager.verifyCredentials("other", "daisy050491"))
        assertFalse(SessionManager.verifyCredentials("", ""))
    }
}
