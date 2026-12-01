package com.tck.factoryflow.auth

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class OfflineCredentialStoreTest {
    @Test
    fun unknownOrIncorrectPasswordsFailClosed() {
        val store = OfflineCredentialStore(ApplicationProvider.getApplicationContext())
        val email = "unprovisioned-${UUID.randomUUID()}@example.test"
        assertFalse(store.hasVerifier(email))
        assertFalse(store.verify(email, "any-password"))
        store.enroll(email, "correct-long-password")
        assertTrue(store.verify(email.uppercase(), "correct-long-password"))
        assertFalse(store.verify(email, "incorrect-long-password"))
        assertFalse(store.verify(email, ""))
    }
}
