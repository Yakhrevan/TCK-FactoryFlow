package com.tck.factoryflow.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tck.factoryflow.ui.components.StartupLoginScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.assertFalse

@RunWith(AndroidJUnit4::class)
class StartupLoginFlowTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun offlineSignInShowsCredentialFailure() {
        composeRule.setContent {
            StartupLoginScreen(
                firebaseConfigured = false,
                onFirebaseSignIn = { _, _, _ -> error("Cloud login should not be called") },
                onOfflineSignIn = { _, _, _, onError ->
                    onError("Invalid offline credentials")
                }
            )
        }

        composeRule.onNodeWithText("Admin Email / ID").performTextInput("tester@example.test")
        composeRule.onNodeWithText("Password").performTextInput("wrong-password")
        composeRule.onNodeWithText("Sign In to Admin Portal").performClick()
        composeRule.onNodeWithText("Invalid offline credentials").assertIsDisplayed()
    }

    @Test
    fun roleSelectorShowsStaffAndManagerPortals() {
        composeRule.setContent {
            StartupLoginScreen(
                firebaseConfigured = false,
                onFirebaseSignIn = { _, _, _ -> },
                onOfflineSignIn = { _, _, _, _ -> }
            )
        }
        composeRule.onNodeWithText("Staff", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Staff Email / ID").assertIsDisplayed()
        composeRule.onNodeWithText("Manager", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Manager Email / ID").assertIsDisplayed()
    }

    @Test
    fun cloudMembershipRejectionDoesNotDowngradeToOfflineLogin() {
        var offlineCalled = false
        composeRule.setContent {
            StartupLoginScreen(
                firebaseConfigured = true,
                onFirebaseSignIn = { _, _, onError -> onError("Factory membership inactive") },
                onOfflineSignIn = { _, _, _, _ -> offlineCalled = true }
            )
        }
        composeRule.onNodeWithText("Admin Email / ID").performTextInput("admin@example.test")
        composeRule.onNodeWithText("Password").performTextInput("correct-long-password")
        composeRule.onNodeWithText("Sign In to Admin Portal").performClick()
        composeRule.onNodeWithText("Factory membership inactive").assertIsDisplayed()
        assertFalse("Failed cloud authorization cannot become offline authentication", offlineCalled)
    }
}
