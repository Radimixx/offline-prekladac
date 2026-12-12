package cz.offline.prekladac.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cz.offline.prekladac.R
import cz.offline.prekladac.data.Language
import cz.offline.prekladac.data.Languages
import cz.offline.prekladac.data.statusFor
import cz.offline.prekladac.util.normalizedForSearch

/**
 * Spodní panel pro výběr jazyka s vyhledáváním a stavem offline balíčku.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagePickerSheet(
    title: String,
    selected: Language,
    downloadedCodes: Set<String>,
    downloadingCodes: Set<String>,
    onSelect: (Language) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by rememberSaveable { mutableStateOf("") }

    val filtered = remember(query) {
        val normalized = query.normalizedForSearch()
        if (normalized.isEmpty()) {
            Languages.all
        } else {
            Languages.all.filter {
                it.displayName.normalizedForSearch().contains(normalized) ||
                    it.code.equals(query.trim(), ignoreCase = true)
            }
        }
    }
    val pinned = filtered.filter { it.code in Languages.pinnedCodes }
    val others = filtered.filterNot { it.code in Languages.pinnedCodes }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text(stringResource(R.string.picker_search)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_clear))
                    }
                }
            },
            singleLine = true
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            if (pinned.isNotEmpty()) {
                item(key = "header_pinned") {
                    SectionHeader(stringResource(R.string.picker_main_languages))
                }
                items(pinned, key = { "p_${it.code}" }) { language ->
                    LanguageRow(
                        language = language,
                        isSelected = language.code == selected.code,
                        downloadedCodes = downloadedCodes,
                        downloadingCodes = downloadingCodes,
                        onClick = { onSelect(language) }
                    )
                }
            }
            if (others.isNotEmpty()) {
                item(key = "header_others") {
                    SectionHeader(stringResource(R.string.picker_other_languages))
                }
                items(others, key = { "o_${it.code}" }) { language ->
                    LanguageRow(
                        language = language,
                        isSelected = language.code == selected.code,
                        downloadedCodes = downloadedCodes,
                        downloadingCodes = downloadingCodes,
                        onClick = { onSelect(language) }
                    )
                }
            }
            if (filtered.isEmpty()) {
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

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 4.dp)
    )
}

@Composable
private fun LanguageRow(
    language: Language,
    isSelected: Boolean,
    downloadedCodes: Set<String>,
    downloadingCodes: Set<String>,
    onClick: () -> Unit
) {
    val status = statusFor(language.code, downloadedCodes, downloadingCodes)
    ListItem(
        headlineContent = { Text(language.displayName) },
        supportingContent = { ModelStatusLabel(status) },
        trailingContent = {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = stringResource(R.string.cd_selected),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        colors = ListItemDefaults.colors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
        ),
        modifier = Modifier.clickable(onClick = onClick)
    )
}
