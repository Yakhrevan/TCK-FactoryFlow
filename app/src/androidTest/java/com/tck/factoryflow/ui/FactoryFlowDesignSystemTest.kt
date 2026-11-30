package com.tck.factoryflow.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tck.factoryflow.ui.components.FactoryActionRow
import com.tck.factoryflow.ui.components.FactoryFlowTheme
import com.tck.factoryflow.ui.components.FactoryMetricTile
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
}
