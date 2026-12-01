package com.tck.factoryflow.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Native Material 3 tokens adapted from the editable TCK FactoryFlow Figma design. */
object FactoryFlowColors {
    val Blue = Color(0xFF0756A4)
    val Navy = Color(0xFF102B4E)
    val Muted = Color(0xFF52677D)
    val Background = Color(0xFFF1F7FC)
    val SoftBlue = Color(0xFFE6F0FA)
    val Outline = Color(0xFFDCE7F1)
}

private val factoryFlowScheme = lightColorScheme(
    primary = FactoryFlowColors.Blue,
    onPrimary = Color.White,
    primaryContainer = FactoryFlowColors.SoftBlue,
    onPrimaryContainer = FactoryFlowColors.Navy,
    secondary = FactoryFlowColors.Muted,
    onSecondary = Color.White,
    background = FactoryFlowColors.Background,
    onBackground = FactoryFlowColors.Navy,
    surface = Color.White,
    onSurface = FactoryFlowColors.Navy,
    onSurfaceVariant = FactoryFlowColors.Muted,
    outline = FactoryFlowColors.Outline,
    error = Color(0xFFB3261E)
)

@Composable
fun FactoryFlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = factoryFlowScheme, content = content)
}

/** Consistent page identity and primary action across the seventeen factory modules. */
@Composable
fun FactoryModuleHeader(
    category: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    actionIcon: ImageVector = Icons.Default.Add,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth().semantics { testTag = "module-" + title.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-') },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier.size(50.dp),
            color = FactoryFlowColors.SoftBlue,
            shape = RoundedCornerShape(15.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = FactoryFlowColors.Blue, modifier = Modifier.size(25.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(category.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = FactoryFlowColors.Blue, maxLines = 1)
            Text(title, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, color = FactoryFlowColors.Navy, maxLines = 2)
            Text(subtitle, fontSize = 12.sp, color = FactoryFlowColors.Muted, maxLines = 2)
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Button(
                onClick = onAction,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FactoryFlowColors.Blue)
            ) {
                Icon(actionIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(4.dp))
                Text(actionLabel, fontSize = 12.sp, maxLines = 1)
            }
        }
    }
}

/** A status line that does not imply Firebase configuration means a successful sync. */
@Composable
fun FactoryStatusBanner(message: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = FactoryFlowColors.SoftBlue,
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            color = FactoryFlowColors.Blue,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/** 2-up dashboard metric, responsive to text scale and real stored data. */
@Composable
fun FactoryMetricTile(
    title: String,
    value: String,
    hint: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.heightIn(min = 100.dp).semantics { testTag = "metric-${title.lowercase().replace(' ', '-')}" },
        color = Color.White,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, FactoryFlowColors.Outline.copy(alpha = 0.5f))
    ) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(title, fontSize = 12.sp, color = FactoryFlowColors.Muted, maxLines = 2)
            Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = FactoryFlowColors.Navy, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(hint, fontSize = 10.sp, color = FactoryFlowColors.Muted, maxLines = 2)
        }
    }
}

/** Figma record-row style, with real click semantics and a 64dp+ touch target. */
@Composable
fun FactoryActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 76.dp),
        color = Color.White,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, FactoryFlowColors.Outline.copy(alpha = 0.5f))
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = FactoryFlowColors.Navy, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = FactoryFlowColors.Muted, fontSize = 12.sp)
            }
            Spacer(Modifier.size(4.dp))
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = FactoryFlowColors.Muted)
        }
    }
}
