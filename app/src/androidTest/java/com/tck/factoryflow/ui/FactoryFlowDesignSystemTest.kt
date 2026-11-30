package com.tck.factoryflow.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tck.factoryflow.ui.components.FactoryActionRow
import com.tck.factoryflow.ui.components.FactoryDashboardHero
import com.tck.factoryflow.ui.components.FactoryFlowTheme
import com.tck.factoryflow.ui.components.FactoryMetricTile
import com.tck.factoryflow.ui.components.FactoryModuleHeader
import com.tck.factoryflow.ui.components.FactoryProductionTrend
import com.tck.factoryflow.ui.components.FactoryStatusBanner
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FactoryFlowDesignSystemTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun dashboardMetricsShowRealValuesAndSourceStatus() {
        composeRule.setContent {
            FactoryFlowTheme {
                Column {
                    FactoryStatusBanner("Local records · cloud stock not confirmed")
                    FactoryMetricTile("Good bottles today", "1250", "Accepted output")
                }
            }
        }

        composeRule.onNodeWithTag("metric-good-bottles-today").assertIsDisplayed()
        composeRule.onNodeWithText("1250").assertIsDisplayed()
        composeRule.onNodeWithText("Local records · cloud stock not confirmed").assertIsDisplayed()
    }

    @Test
    fun dashboardActionRowIsAccessibleAndOpensDestination() {
        var clicked = false
        composeRule.setContent {
            FactoryFlowTheme {
                FactoryActionRow("Review warehouse", "Inspect stock and pending sync", onClick = {
                    clicked = true
                })
            }
        }

        composeRule.onNodeWithText("Review warehouse").performClick()
        composeRule.runOnIdle { assertTrue(clicked) }
    }

    @Test
    fun originalBrandLogoAndPersistedProductionYieldAreVisible() {
        composeRule.setContent {
            FactoryFlowTheme {
                FactoryDashboardHero(
                    goodBottles = 800,
                    totalBottles = 1000,
                    cloudSession = false,
                    role = "manager"
                )
            }
        }

        composeRule.onNodeWithContentDescription("Original TCK brand logo").assertIsDisplayed()
        composeRule.onNodeWithText("800").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Production yield 80 percent").assertIsDisplayed()
        composeRule.onNodeWithText("Local records · not cloud verified").assertIsDisplayed()
    }

    @Test
    fun emptyTrendExplainsMissingRecordsWithoutInventingData() {
        composeRule.setContent {
            FactoryFlowTheme {
                FactoryProductionTrend(listOf("M", "T", "W", "T", "F", "S", "S").map { it to 0 })
            }
        }

        composeRule.onNodeWithText("No production recorded in this period").assertIsDisplayed()
    }

    @Test
    fun moduleHeaderKeepsAWorkingPrimaryAction() {
        var created = false
        composeRule.setContent {
            FactoryFlowTheme {
                FactoryModuleHeader(
                    category = "Inventory control",
                    title = "Finished stock",
                    subtitle = "Complete packs and loose bottles",
                    icon = Icons.Default.Inventory2,
                    actionLabel = "Add",
                    onAction = { created = true }
                )
            }
        }

        composeRule.onNodeWithText("Add").performClick()
        composeRule.runOnIdle { assertTrue(created) }
    }
}
