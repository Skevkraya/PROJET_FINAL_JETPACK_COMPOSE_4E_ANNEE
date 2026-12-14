package com.esgi.sounddeck.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.esgi.sounddeck.R

@Composable
fun SearchResultItem(
    item: SearchResultUi,
    onTogglePreview: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
    isOffline: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PreviewButton(item, onTogglePreview, enabled = !isOffline)
        Column(Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (item.hasFailed) "Extrait indisponible" else item.details,
                style = MaterialTheme.typography.bodySmall,
                color = if (item.hasFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ImportButton(state = item.importState, enabled = !isOffline, onImport = onImport)
    }
}

/** Download icon, then a spinner while importing, then « Importé » as in the mockup. */
@Composable
private fun ImportButton(state: ImportState, enabled: Boolean, onImport: () -> Unit) {
    when (state) {
        ImportState.NOT_IMPORTED -> IconButton(onClick = onImport, enabled = enabled) {
            Icon(painterResource(R.drawable.ic_download), contentDescription = "Importer")
        }
        ImportState.IMPORTING -> Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
        }
        ImportState.IMPORTED -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Text("Importé", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun PreviewButton(item: SearchResultUi, onTogglePreview: () -> Unit, enabled: Boolean) {
    val description = if (item.isPlaying || item.isBuffering) "Arrêter l'extrait" else "Écouter l'extrait"
    if (item.isPlaying || item.isBuffering) {
        FilledIconButton(onClick = onTogglePreview, enabled = enabled) {
            if (item.isBuffering) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Icon(painterResource(R.drawable.ic_pause), contentDescription = description)
            }
        }
    } else {
        FilledTonalIconButton(onClick = onTogglePreview, enabled = enabled) {
            Icon(painterResource(R.drawable.ic_play_arrow), contentDescription = description)
        }
    }
}

/** Grey placeholder shown while results are loading. */
@Composable
fun SearchResultSkeleton(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.surfaceVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier
                .size(40.dp)
                .background(color, CircleShape),
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonLine(width = 160.dp)
            SkeletonLine(width = 96.dp)
        }
    }
}

@Composable
private fun SkeletonLine(width: Dp) {
    Box(
        Modifier
            .size(width = width, height = 12.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp)),
    )
}
