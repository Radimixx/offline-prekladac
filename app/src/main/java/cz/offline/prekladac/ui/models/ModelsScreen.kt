package cz.offline.prekladac.ui.models

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.offline.prekladac.R
import cz.offline.prekladac.data.Language
import cz.offline.prekladac.data.ModelStatus
import cz.offline.prekladac.ui.components.CellularDownloadDialog
import cz.offline.prekladac.ui.components.ConfirmDeleteDialog
import cz.offline.prekladac.ui.components.ModelStatusLabel
import cz.offline.prekladac.ui.components.SectionHeader

/**
 * Správce offline jazykových balíčků.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelsScreen(viewModel: ModelsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) { viewModel.refresh() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.models_title)) },
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.models_refresh))
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            item(key = "info") {
                InfoCard(downloadedCount = state.downloadedCount, totalCount = state.totalCount)
            }
            item(key = "search") {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text(stringResource(R.string.picker_search)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_clear))
                            }
                        }
                    },
                    singleLine = true
                )
            }

            if (!state.loaded) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                if (state.downloaded.isNotEmpty()) {
                    item(key = "header_downloaded") {
                        SectionHeader(stringResource(R.string.models_section_downloaded))
                    }
                    items(state.downloaded, key = { "d_${it.language.code}" }) { item ->
                        ModelRow(
                            item = item,
                            onDownload = { viewModel.download(item.language) },
                            onDelete = { viewModel.requestDelete(item.language) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
                if (state.available.isNotEmpty()) {
                    item(key = "header_available") {
                        SectionHeader(stringResource(R.string.models_section_available))
                    }
                    items(state.available, key = { "a_${it.language.code}" }) { item ->
                        ModelRow(
                            item = item,
                            onDownload = { viewModel.download(item.language) },
                            onDelete = { viewModel.requestDelete(item.language) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
                if (state.downloaded.isEmpty() && state.available.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = stringResource(R.string.picker_no_results),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            }
        }
    }

    state.pendingCellularDownload?.let { language ->
        CellularDownloadDialog(
            languageNames = language.displayName,
            onConfirm = viewModel::confirmCellularDownload,
            onDismiss = viewModel::dismissCellularDownload
        )
    }

    state.pendingDelete?.let { language: Language ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.delete_model_title),
            text = stringResource(R.string.delete_model_text, language.displayName),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete
        )
    }
}

@Composable
private fun InfoCard(downloadedCount: Int, totalCount: Int) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Info, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.models_info, downloadedCount, totalCount),
                    style = MaterialTheme.typography.titleSmall
                )
            }
            if (totalCount > 0) {
                LinearProgressIndicator(
                    progress = { downloadedCount.toFloat() / totalCount.toFloat() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text(
                text = stringResource(R.string.models_info_detail),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun ModelRow(
    item: LanguageModelItem,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    ListItem(
        modifier = modifier,
        leadingContent = {
            when (item.status) {
                ModelStatus.DOWNLOADED -> Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                ModelStatus.DOWNLOADING -> Icon(
                    imageVector = Icons.Outlined.CloudDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary
                )
                ModelStatus.NOT_DOWNLOADED -> Icon(
                    imageVector = Icons.Outlined.CloudDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        headlineContent = { Text(item.language.displayName) },
        supportingContent = { ModelStatusLabel(item.status) },
        trailingContent = {
            when (item.status) {
                ModelStatus.DOWNLOADED -> IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.cd_delete))
                }
                ModelStatus.DOWNLOADING -> CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp
                )
                ModelStatus.NOT_DOWNLOADED -> FilledTonalButton(onClick = onDownload) {
                    Text(stringResource(R.string.models_download))
                }
            }
        }
    )
}
