package com.tck.factoryflow.auth

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tck.factoryflow.data.FactoryDatabase
import com.tck.factoryflow.data.StaffMemberEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assume.assumeFalse
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class FactorySessionPersistenceTest {
    @Test
    fun provisionedOfflineSessionSurvivesRepositoryRecreationAndLogoutClearsIt() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val suffix = UUID.randomUUID().toString()
        val email = "session-$suffix@example.test"
        val uid = "test-$suffix"
        val staff = StaffMemberEntity(
            uid = uid,
            name = "Session Test Staff",
            email = email,
            role = "viewer",
            allowedModules = "REPORTS",
            active = true
        )
        val dao = FactoryDatabase.get(context).factoryDao()
        dao.insertStaffMember(staff)
        OfflineCredentialStore(context).enroll(email, "temporary-test-password")

        val auth = FactoryAuthRepository(context)
        try {
            auth.saveLocalSession(
                FactorySession(
                    uid = uid,
                    email = email,
                    organisationId = "tck-factory-01",
                    role = "viewer",
                    name = staff.name,
                    allowedModules = staff.allowedModules,
                    isCloud = false
                )
            )

            // A new repository instance reads disk-backed identity state, as
            // it would when MainActivity recreates the auth repository.
            val resumed = FactoryAuthRepository(context).currentSession()
            assertNotNull(resumed)
            assertEquals(uid, resumed?.uid)
            assertEquals(email, resumed?.email)
            assertEquals("REPORTS", resumed?.allowedModules)
            assertEquals(false, resumed?.isCloud)

            auth.signOut()
            assertNull(FactoryAuthRepository(context).currentSession())
        } finally {
            auth.signOut()
        }
    }

    @Test
    fun localStaffRegistrationCreatesVerifiedCredentialsAndLogoutClearsSession() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val repository = FactoryAuthRepository(context)
            // Never create a real Firebase account from an instrumentation test.
            assumeFalse("Offline-only test; Firebase is configured", repository.hasFirebase())

            val email = "registered-${UUID.randomUUID()}@example.test"
            try {
                val created = repository.createStaffAccount(
                    name = "Registered Test Staff",
                    email = email,
                    password = "test-offline-credential-2026",
                    role = "viewer",
                    allowedModules = "REPORTS",
                    creatorUid = "local-test-owner"
                )
                assertEquals(email, created.email)
                assertEquals("viewer", created.role)
                assertTrue(OfflineCredentialStore(context).verify(email, "test-offline-credential-2026"))
                assertNotNull(FactoryDatabase.get(context).factoryDao().staffByEmail(email))

                repository.saveLocalSession(
                    FactorySession(
                        uid = created.uid,
                        email = email,
                        organisationId = "tck-factory-01",
                        role = created.role,
                        allowedModules = created.allowedModules
                    )
                )
                assertNotNull(FactoryAuthRepository(context).currentSession())
                repository.signOut()
                assertNull(FactoryAuthRepository(context).currentSession())
            } finally {
                repository.signOut()
            }
        }
    }
}
