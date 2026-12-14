package dev.cyrzan.skeleton.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

enum class DsSeverity { Info, Warning, Success }

/**
 * A message with an icon: maintenance notice, tip, confirmation.
 *
 * @param icon `null` = the severity's default icon.
 * @param onClick `null` = not clickable.
 */
@Composable
fun DsInfoCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    severity: DsSeverity = DsSeverity.Info,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = when (severity) {
        DsSeverity.Info -> CardDefaults.cardColors(containerColor = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer)
        DsSeverity.Warning -> CardDefaults.cardColors(containerColor = scheme.errorContainer, contentColor = scheme.onErrorContainer)
        DsSeverity.Success -> CardDefaults.cardColors(containerColor = scheme.tertiaryContainer, contentColor = scheme.onTertiaryContainer)
    }
    val content: @Composable () -> Unit = {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // The severity is in the texts; the icon only repeats it.
            Icon(icon ?: severity.defaultIcon(), contentDescription = null)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                Text(body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier, colors = colors) { content() }
    } else {
        Card(modifier = modifier, colors = colors) { content() }
    }
}

private fun DsSeverity.defaultIcon() = when (this) {
    DsSeverity.Info -> Icons.Filled.Info
    DsSeverity.Warning -> Icons.Filled.Warning
    DsSeverity.Success -> Icons.Filled.CheckCircle
}
