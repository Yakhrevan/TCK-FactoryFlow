package com.tck.factoryflow.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tck.factoryflow.R
import java.text.NumberFormat
import java.util.Locale

private val Ink = Color(0xFF0B2240)
private val Sky = Color(0xFF65D0FA)

/**
 * Overview built from persisted production records. No invented targets or
 * claims that a cloud session equals a completed synchronization.
 */
@Composable
fun FactoryDashboardHero(
    goodBottles: Int,
    totalBottles: Int,
    cloudSession: Boolean,
    role: String,
    modifier: Modifier = Modifier
) {
    val yieldFraction = if (totalBottles > 0) {
        (goodBottles.toFloat() / totalBottles).coerceIn(0f, 1f)
    } else 0f
    val yieldPercent = (yieldFraction * 100).toInt()

    Surface(
        modifier = modifier.fillMaxWidth().semantics { testTag = "dashboard-hero" },
        shape = RoundedCornerShape(22.dp),
        color = Ink
    ) {
        Column(
            Modifier.background(Brush.linearGradient(listOf(Ink, Color(0xFF12457C))))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = Color.White, modifier = Modifier.size(54.dp)) {
                    Image(
                        painter = painterResource(R.drawable.tck_brand),
                        contentDescription = "Original TCK brand logo",
                        modifier = Modifier.padding(4.dp)
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("TCK FACTORYFLOW", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    Text("Factory operations overview", color = Color(0xFFC7DBEF), fontSize = 12.sp)
                }
                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Sky, modifier = Modifier.size(24.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Surface(shape = RoundedCornerShape(20.dp), color = Color(0xFF244B73)) {
                    Text(
                        role.uppercase().ifBlank { "STAFF" },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Text(
                    if (cloudSession) "Cloud account · sync unverified" else "Local records · not cloud verified",
                    color = Color(0xFFC7DBEF),
                    fontSize = 10.sp,
                    maxLines = 2
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("GOOD BOTTLES TODAY", color = Sky, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                    Text(NumberFormat.getIntegerInstance(Locale.US).format(goodBottles), color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${NumberFormat.getIntegerInstance(Locale.US).format(totalBottles)} produced · saved records", color = Color(0xFFC7DBEF), fontSize = 11.sp)
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(88.dp).semantics { contentDescription = "Production yield $yieldPercent percent" }) {
                    CircularProgressIndicator(
                        progress = { yieldFraction },
                        modifier = Modifier.fillMaxSize(),
                        color = Sky,
                        trackColor = Color(0xFF31577F),
                        strokeWidth = 8.dp
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$yieldPercent%", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("yield", color = Color(0xFFC7DBEF), fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

/** A genuine seven-day visualization of production entries, including empty periods. */
@Composable
fun FactoryProductionTrend(
    dailyGoodBottles: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    require(dailyGoodBottles.size == 7) { "Trend requires exactly seven days" }
    val maxValue = dailyGoodBottles.maxOf { it.second }.coerceAtLeast(1)
    val total = dailyGoodBottles.sumOf { it.second }

    Surface(modifier = modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Production trend", color = FactoryFlowColors.Navy, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Last 7 days · good bottles", color = FactoryFlowColors.Muted, fontSize = 12.sp)
                }
                Text(NumberFormat.getIntegerInstance(Locale.US).format(total), color = FactoryFlowColors.Blue, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
            if (total == 0) {
                Text("No production recorded in this period", color = FactoryFlowColors.Muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 22.dp))
            } else {
                Canvas(Modifier.fillMaxWidth().height(112.dp).semantics { contentDescription = "Seven-day good bottle production bar chart" }) {
                    val gap = size.width / 7f
                    val barWidth = gap * 0.52f
                    for (step in 1..3) {
                        val y = size.height * step / 4f
                        drawLine(Color(0xFFE1EAF3), start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }
                    dailyGoodBottles.forEachIndexed { index, (_, count) ->
                        val barHeight = (count.toFloat() / maxValue) * (size.height - 5.dp.toPx())
                        drawRoundRect(
                            color = if (index == 6) FactoryFlowColors.Blue else Color(0xFF7BAEE1),
                            topLeft = Offset(index * gap + (gap - barWidth) / 2f, size.height - barHeight),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    dailyGoodBottles.forEach { (label, _) ->
                        Text(label, modifier = Modifier.weight(1f), color = FactoryFlowColors.Muted, fontSize = 10.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
        }
    }
}
