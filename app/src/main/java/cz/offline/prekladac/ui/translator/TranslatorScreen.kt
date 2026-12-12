package cz.offline.prekladac.ui.translator

import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.OfflineBolt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.offline.prekladac.R
import cz.offline.prekladac.data.Language
import cz.offline.prekladac.data.ModelStatus
import cz.offline.prekladac.data.statusFor
import cz.offline.prekladac.ui.components.CellularDownloadDialog
import cz.offline.prekladac.ui.components.LanguagePickerSheet
import cz.offline.prekladac.ui.components.ModelStatusIcon
import cz.offline.prekladac.ui.theme.FavoriteStar
import kotlinx.coroutines.launch

private enum class PickerTarget { SOURCE, TARGET }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslatorScreen(viewModel: TranslatorViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copiedMessage = stringResource(R.string.msg_copied)
    val clipboardEmptyMessage = stringResource(R.string.msg_clipboard_empty)
    var picker by rememberSaveable { mutableStateOf<PickerTarget?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.mabri_logo),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.app_name))
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LanguageBar(
                source = state.source,
                target = state.target,
                sourceStatus = statusFor(state.source.code, state.downloadedCodes, state.downloadingCodes),
                targetStatus = statusFor(state.target.code, state.downloadedCodes, state.downloadingCodes),
                showStatus = state.modelsLoaded,
                onSourceClick = { picker = PickerTarget.SOURCE },
                onTargetClick = { picker = PickerTarget.TARGET },
                onSwap = viewModel::swapLanguages
            )

            if (state.missingModels.isNotEmpty()) {
                MissingModelsBanner(
                    languages = state.missingModels,
                    downloadingCodes = state.downloadingCodes,
                    onDownload = viewModel::requestDownloadMissing
                )
            }

            InputCard(
                language = state.source,
                text = state.input,
                isSpeaking = state.isSpeaking,
                onTextChange = viewModel::onInputChange,
                onClear = viewModel::clearInput,
                onPaste = {
                    val text = clipboard.getText()?.text
                    if (text.isNullOrEmpty()) {
                        scope.launch { snackbarHostState.showSnackbar(clipboardEmptyMessage) }
                    } else {
                        viewModel.pasteText(text)
                    }
                },
                onSpeak = viewModel::speakInput
            )

            OutputCard(
                language = state.target,
                output = state.output,
                isTranslating = state.isTranslating,
                error = state.error,
                isFavorite = state.isFavorite,
                isSpeaking = state.isSpeaking,
                onToggleFavorite = viewModel::toggleFavorite,
                onSpeak = viewModel::speakOutput,
                onCopy = {
                    clipboard.setText(AnnotatedString(state.output))
                    viewModel.onCopied()
                    // Android 13+ zobrazuje vlastní systémové potvrzení kopírování.
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
                    }
                }
            )

            if (state.missingModels.isEmpty() && state.modelsLoaded) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OfflineBolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.offline_ready_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    picker?.let { target ->
        LanguagePickerSheet(
            title = stringResource(
                if (target == PickerTarget.SOURCE) R.string.source_language else R.string.target_language
            ),
            selected = if (target == PickerTarget.SOURCE) state.source else state.target,
            downloadedCodes = state.downloadedCodes,
            downloadingCodes = state.downloadingCodes,
            onSelect = { language ->
                if (target == PickerTarget.SOURCE) viewModel.setSource(language) else viewModel.setTarget(language)
                picker = null
            },
            onDismiss = { picker = null }
        )
    }

    state.pendingCellularDownload?.let { languages ->
        CellularDownloadDialog(
            languageNames = languages.joinToString(", ") { it.displayName },
            onConfirm = viewModel::confirmCellularDownload,
            onDismiss = viewModel::dismissCellularDownload
        )
    }
}

@Composable
private fun LanguageBar(
    source: Language,
    target: Language,
    sourceStatus: ModelStatus,
    targetStatus: ModelStatus,
    showStatus: Boolean,
    onSourceClick: () -> Unit,
    onTargetClick: () -> Unit,
    onSwap: () -> Unit
) {
    var rotation by remember { mutableFloatStateOf(0f) }
    val animatedRotation by animateFloatAsState(targetValue = rotation, label = "swapRotation")

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LanguageButton(
                language = source,
                status = sourceStatus,
                showStatus = showStatus,
                onClick = onSourceClick,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                rotation += 180f
                onSwap()
            }) {
                Icon(
                    imageVector = Icons.Filled.SwapHoriz,
                    contentDescription = stringResource(R.string.cd_swap),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.rotate(animatedRotation)
                )
            }
            LanguageButton(
                language = target,
                status = targetStatus,
                showStatus = showStatus,
                onClick = onTargetClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun LanguageButton(
    language: Language,
    status: ModelStatus,
    showStatus: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TextButton(onClick = onClick, modifier = modifier) {
        Text(
            text = language.displayName,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (showStatus) {
            Spacer(Modifier.width(6.dp))
            ModelStatusIcon(status = status, modifier = Modifier.size(16.dp))
        }
        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
    }
}

@Composable
private fun MissingModelsBanner(
    languages: List<Language>,
    downloadingCodes: Set<String>,
    onDownload: () -> Unit
) {
    val names = languages.joinToString(", ") { it.displayName }
    val allDownloading = languages.all { it.code in downloadingCodes }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CloudOff, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.missing_models_title),
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Text(
                text = stringResource(R.string.missing_models_text, names),
                style = MaterialTheme.typography.bodyMedium
            )
            if (allDownloading) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.downloading), style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Button(onClick = onDownload) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.download_now))
                }
            }
        }
    }
}

@Composable
private fun InputCard(
    language: Language,
    text: String,
    isSpeaking: Boolean,
    onTextChange: (String) -> Unit,
    onClear: () -> Unit,
    onPaste: () -> Unit,
    onSpeak: () -> Unit
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(top = 12.dp, bottom = 4.dp, end = 4.dp)) {
            Text(
                text = language.displayName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            TextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp),
                placeholder = { Text(stringResource(R.string.input_placeholder)) },
                textStyle = MaterialTheme.typography.titleLarge,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        R.string.char_counter,
                        text.length,
                        TranslatorViewModel.MAX_INPUT_LENGTH
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 16.dp)
                        .weight(1f)
                )
                SpeakButton(isSpeaking = isSpeaking, enabled = text.isNotBlank(), onClick = onSpeak)
                IconButton(onClick = onPaste) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = stringResource(R.string.cd_paste))
                }
                IconButton(onClick = onClear, enabled = text.isNotEmpty()) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_clear))
                }
            }
        }
    }
}

@Composable
private fun OutputCard(
    language: Language,
    output: String,
    isTranslating: Boolean,
    error: String?,
    isFavorite: Boolean,
    isSpeaking: Boolean,
    onToggleFavorite: () -> Unit,
    onSpeak: () -> Unit,
    onCopy: () -> Unit
) {
    val hasResult = output.isNotBlank() && error == null
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 4.dp, bottom = 4.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = language.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                if (isTranslating) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                }
            }
            Spacer(Modifier.size(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .padding(end = 12.dp)
            ) {
                when {
                    error != null -> Text(
                        text = error,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    output.isNotBlank() -> SelectionContainer {
                        Text(text = output, style = MaterialTheme.typography.titleLarge)
                    }
                    else -> Text(
                        text = stringResource(R.string.output_placeholder),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.5f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                ResultActions(
                    hasResult = hasResult && !isTranslating,
                    isFavorite = isFavorite,
                    isSpeaking = isSpeaking,
                    onToggleFavorite = onToggleFavorite,
                    onSpeak = onSpeak,
                    onCopy = onCopy
                )
            }
        }
    }
}

@Composable
private fun RowScope.ResultActions(
    hasResult: Boolean,
    isFavorite: Boolean,
    isSpeaking: Boolean,
    onToggleFavorite: () -> Unit,
    onSpeak: () -> Unit,
    onCopy: () -> Unit
) {
    IconButton(onClick = onToggleFavorite, enabled = hasResult) {
        Icon(
            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
            contentDescription = stringResource(
                if (isFavorite) R.string.cd_favorite_remove else R.string.cd_favorite_add
            ),
            tint = if (isFavorite && hasResult) FavoriteStar else androidx.compose.material3.LocalContentColor.current
        )
    }
    SpeakButton(isSpeaking = isSpeaking, enabled = hasResult, onClick = onSpeak)
    IconButton(onClick = onCopy, enabled = hasResult) {
        Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.cd_copy))
    }
}

@Composable
private fun SpeakButton(isSpeaking: Boolean, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled || isSpeaking) {
        if (isSpeaking) {
            Icon(Icons.Filled.Stop, contentDescription = stringResource(R.string.cd_stop_speaking))
        } else {
            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = stringResource(R.string.cd_speak))
        }
    }
}
