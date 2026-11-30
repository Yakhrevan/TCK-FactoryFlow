package com.tck.factoryflow.ui

import android.content.Context
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tck.factoryflow.MainActivity
import com.tck.factoryflow.auth.FactoryAuthRepository
import com.tck.factoryflow.auth.FactorySession
import com.tck.factoryflow.auth.OfflineCredentialStore
import com.tck.factoryflow.data.FactoryDatabase
import com.tck.factoryflow.data.StaffMemberEntity
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/** Actual MainActivity journey with a provisioned local staff session. */
@RunWith(AndroidJUnit4::class)
class FactoryNavigationSmokeTest {
    @get:Rule val composeRule = createEmptyComposeRule()

    @Test
    fun offlineStaffCanOpenDashboardAndPrimaryAndSecondaryModules() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val id = UUID.randomUUID().toString()
        val email = "nav-$id@example.test"
        val uid = "nav-$id"
        val auth = FactoryAuthRepository(context)
        FactoryDatabase.get(context).factoryDao().insertStaffMember(
            StaffMemberEntity(uid = uid, name = "Nav Test", email = email, role = "viewer", active = true)
        )
        OfflineCredentialStore(context).enroll(email, "navigation-test-password")
        auth.saveLocalSession(
            FactorySession(uid = uid, email = email, organisationId = "tck-factory-01", role = "viewer")
        )

        var scenario: ActivityScenario<MainActivity>? = null
        try {
            scenario = ActivityScenario.launch(MainActivity::class.java)
            composeRule.waitUntil(timeoutMillis = 20_000) {
                composeRule.onAllNodesWithTag("dashboard-hero").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("dashboard-hero").assertExists()

            composeRule.onNodeWithTag("nav-production").performClick()
            composeRule.onNodeWithTag("module-production").assertExists()

            composeRule.onNodeWithTag("nav-stock").performClick()
            composeRule.onNodeWithTag("module-finished-stock").assertExists()

            composeRule.onNodeWithTag("nav-dispatch").performClick()
            composeRule.onNodeWithTag("module-dispatch").assertExists()

            composeRule.onNodeWithTag("nav-more").performClick()
            composeRule.onNodeWithTag("full-menu-list").performScrollToNode(
                hasTestTag("menu-bottle-products-catalog")
            )
            composeRule.onNodeWithTag("menu-bottle-products-catalog").performClick()
            composeRule.onNodeWithTag("module-bottle-products").assertExists()

            composeRule.onNodeWithTag("nav-more").performClick()
            composeRule.onNodeWithTag("full-menu-list").performScrollToNode(
                hasTestTag("menu-factory-reports-csv")
            )
            composeRule.onNodeWithTag("menu-factory-reports-csv").performClick()
            composeRule.onNodeWithTag("module-reports").assertExists()

            composeRule.onNodeWithTag("nav-home").performClick()
            composeRule.onNodeWithTag("dashboard-hero").assertExists()
        } finally {
            scenario?.close()
            auth.signOut()
        }
    }
}
