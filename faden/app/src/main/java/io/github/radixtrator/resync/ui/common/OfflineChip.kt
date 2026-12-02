package io.github.radixtrator.resync.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.radixtrator.resync.i18n.t

/**
 * The pill over a feed or thread that was loaded from the offline cache because the network failed. Tapping it
 * tries the network again.
 */
@Composable
fun OfflineChip(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onRetry,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shadowElevation = 3.dp,
        modifier = modifier.padding(top = 8.dp),
    ) {
        Row(
            Modifier.padding(start = 12.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(t("Offline – showing saved copy"), style = MaterialTheme.typography.labelLarge)
            Icon(Symbols.Refresh, t("Retry"), Modifier.size(16.dp))
        }
    }
}
