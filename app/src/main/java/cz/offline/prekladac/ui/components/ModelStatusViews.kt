package cz.offline.prekladac.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cz.offline.prekladac.R
import cz.offline.prekladac.data.ModelStatus

/** Textový popisek stavu jazykového balíčku. */
@Composable
fun ModelStatusLabel(status: ModelStatus, modifier: Modifier = Modifier) {
    val text = when (status) {
        ModelStatus.DOWNLOADED -> stringResource(R.string.status_downloaded)
        ModelStatus.DOWNLOADING -> stringResource(R.string.status_downloading)
        ModelStatus.NOT_DOWNLOADED -> stringResource(R.string.status_not_downloaded)
    }
    val color = when (status) {
        ModelStatus.DOWNLOADED -> MaterialTheme.colorScheme.primary
        ModelStatus.DOWNLOADING -> MaterialTheme.colorScheme.tertiary
        ModelStatus.NOT_DOWNLOADED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = modifier
    )
}

/** Malá ikona stavu jazykového balíčku. */
@Composable
fun ModelStatusIcon(status: ModelStatus, modifier: Modifier = Modifier) {
    when (status) {
        ModelStatus.DOWNLOADED -> Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = stringResource(R.string.cd_downloaded),
            modifier = modifier,
            tint = MaterialTheme.colorScheme.primary
        )
        ModelStatus.DOWNLOADING -> CircularProgressIndicator(
            modifier = modifier,
            strokeWidth = 2.dp
        )
        ModelStatus.NOT_DOWNLOADED -> Icon(
            imageVector = Icons.Outlined.CloudDownload,
            contentDescription = stringResource(R.string.cd_not_downloaded),
            modifier = modifier,
            tint = MaterialTheme.colorScheme.error
        )
    }
}
