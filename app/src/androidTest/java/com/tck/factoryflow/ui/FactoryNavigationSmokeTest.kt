package com.tck.factoryflow.ui

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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
import java.io.File
import java.io.FileOutputStream

/** Actual MainActivity journey with a provisioned local staff session. */
@RunWith(AndroidJUnit4::class)
class FactoryNavigationSmokeTest {
    @get:Rule val composeRule = createEmptyComposeRule()

    /** Best-effort evidence only: a headless ATD can decline framebuffer capture. */
    private fun capturePage(context: Context, pageName: String) {
        try {
            composeRule.waitForIdle()
            val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
            try {
                val folder = context.getExternalFilesDir("qa-screenshots") ?: return
                check(folder.exists() || folder.mkdirs()) { "Unable to create QA screenshot folder" }
                FileOutputStream(File(folder, "$pageName.png")).use { output ->
                    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) { "Screenshot encoding failed" }
                }
            } finally {
                bitmap.recycle()
            }
        } catch (error: Exception) {
            Log.w("TCK_QA", "Screenshot unavailable for $pageName", error)
        }
    }

    @Test
    fun offlineAdminCanOpenAllSeventeenDestinationsAndRecreateActivity() {
        runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val id = UUID.randomUUID().toString()
        val email = "nav-$id@example.test"
        val uid = "nav-$id"
        val auth = FactoryAuthRepository(context)
        FactoryDatabase.get(context).factoryDao().insertStaffMember(
            StaffMemberEntity(uid = uid, name = "Nav Test Admin", email = email, role = "admin", active = true)
        )
        OfflineCredentialStore(context).enroll(email, "navigation-test-password")
        auth.saveLocalSession(
            FactorySession(uid = uid, email = email, organisationId = "tck-factory-01", role = "admin")
        )

        var scenario: ActivityScenario<MainActivity>? = null
        try {
            scenario = ActivityScenario.launch(MainActivity::class.java)
            composeRule.waitUntil(timeoutMillis = 20_000) {
                composeRule.onAllNodesWithTag("dashboard-hero").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("dashboard-hero").assertExists()
            capturePage(context, "00-overview")

            composeRule.onNodeWithTag("nav-production").performClick()
            composeRule.onNodeWithTag("module-production").assertExists()
            capturePage(context, "01-production")

            composeRule.onNodeWithTag("nav-stock").performClick()
            composeRule.onNodeWithTag("module-finished-stock").assertExists()
            capturePage(context, "02-stock")

            composeRule.onNodeWithTag("nav-dispatch").performClick()
            composeRule.onNodeWithTag("module-dispatch").assertExists()
            capturePage(context, "03-dispatch")

            fun openMenuModule(menuTag: String, moduleTag: String) {
                composeRule.onNodeWithTag("nav-more").performClick()
                composeRule.onNodeWithTag("full-menu-list").performScrollToNode(hasTestTag(menuTag))
                composeRule.onNodeWithTag(menuTag).performClick()
                composeRule.onNodeWithTag(moduleTag).assertExists()
                capturePage(context, moduleTag.removePrefix("module-"))
            }

            listOf(
                "menu-bottle-products-catalog" to "module-bottle-products",
                "menu-packing-line-bundles" to "module-packing",
                "menu-electricity-energy" to "module-electricity",
                "menu-customer-directory" to "module-customers",
                "menu-machines-maintenance" to "module-machinery",
                "menu-quality-control-defect-log" to "module-inspections",
                "menu-daily-production-planning" to "module-production-planning",
                "menu-inventory-movements-audit" to "module-stock-movements",
                "menu-sales-orders" to "module-sales-orders",
                "menu-cloud-sync-outbox" to "module-offline-sync",
                "menu-security-audit-trail" to "module-audit-history",
                "menu-team-staff-access" to "module-team-access",
                "menu-factory-reports-csv" to "module-reports"
            ).forEach { (menuTag, moduleTag) -> openMenuModule(menuTag, moduleTag) }

            composeRule.onNodeWithTag("nav-home").performClick()
            composeRule.onNodeWithTag("dashboard-hero").assertExists()
            scenario?.recreate()
            composeRule.waitUntil(timeoutMillis = 20_000) {
                composeRule.onAllNodesWithTag("dashboard-hero").fetchSemanticsNodes().isNotEmpty()
            }
            capturePage(context, "99-overview-after-recreate")
        } finally {
            scenario?.close()
            auth.signOut()
        }
        }
    }
}
