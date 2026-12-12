package cz.offline.prekladac.ui.translator

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cz.offline.prekladac.PrekladacApp
import cz.offline.prekladac.R
import cz.offline.prekladac.data.AppPreferences
import cz.offline.prekladac.data.HistoryRepository
import cz.offline.prekladac.data.Language
import cz.offline.prekladac.data.Languages
import cz.offline.prekladac.data.ModelRepository
import cz.offline.prekladac.data.TranslationRepository
import cz.offline.prekladac.data.db.TranslationEntity
import cz.offline.prekladac.tts.TtsManager
import cz.offline.prekladac.util.NetworkMonitor
import cz.offline.prekladac.util.NetworkType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TranslatorUiState(
    val source: Language = Languages.defaultSource,
    val target: Language = Languages.defaultTarget,
    val input: String = "",
    val output: String = "",
    val isTranslating: Boolean = false,
    val error: String? = null,
    val modelsLoaded: Boolean = false,
    val downloadedCodes: Set<String> = emptySet(),
    val downloadingCodes: Set<String> = emptySet(),
    /** Jazyky aktuálního páru, které ještě nejsou stažené. */
    val missingModels: List<Language> = emptyList(),
    val isFavorite: Boolean = false,
    val isSpeaking: Boolean = false,
    /** Neprázdné = zobrazit dialog o stahování přes mobilní data. */
    val pendingCellularDownload: List<Language>? = null
)

private data class TranslationRequest(
    val text: String,
    val source: String,
    val target: String,
    val ready: Boolean
)

private data class EntryKey(
    val text: String,
    val source: String,
    val target: String
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class TranslatorViewModel(
    private val app: Application,
    private val modelRepository: ModelRepository,
    private val translationRepository: TranslationRepository,
    private val historyRepository: HistoryRepository,
    private val preferences: AppPreferences,
    private val networkMonitor: NetworkMonitor,
    private val tts: TtsManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TranslatorUiState(
            source = Languages.byCode(preferences.sourceLanguage),
            target = Languages.byCode(preferences.targetLanguage)
        )
    )
    val uiState: StateFlow<TranslatorUiState> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    /** Jednorázové zprávy pro Snackbar. */
    val messages: Flow<String> = _messages.receiveAsFlow()

    private var historySaveJob: Job? = null

    init {
        // Stav stažených / stahovaných modelů
        viewModelScope.launch {
            combine(
                modelRepository.downloaded,
                modelRepository.downloading,
                modelRepository.isLoaded
            ) { downloaded, downloading, loaded -> Triple(downloaded, downloading, loaded) }
                .collect { (downloaded, downloading, loaded) ->
                    _uiState.update {
                        it.copy(
                            downloadedCodes = downloaded,
                            downloadingCodes = downloading,
                            modelsLoaded = loaded,
                            missingModels = computeMissing(it.source, it.target, downloaded, loaded)
                        )
                    }
                }
        }

        // Stav hlasového výstupu
        viewModelScope.launch {
            tts.isSpeaking.collect { speaking -> _uiState.update { it.copy(isSpeaking = speaking) } }
        }

        // Automatický překlad v reálném čase s debounce 300 ms
        viewModelScope.launch {
            _uiState
                .map {
                    TranslationRequest(
                        text = it.input.trim(),
                        source = it.source.code,
                        target = it.target.code,
                        ready = it.modelsLoaded && it.missingModels.isEmpty()
                    )
                }
                .distinctUntilChanged()
                .debounce { request -> if (request.text.isEmpty()) 0L else DEBOUNCE_MS }
                .collectLatest { request -> performTranslation(request) }
        }

        // Je aktuální překlad v oblíbených?
        viewModelScope.launch {
            _uiState
                .map { EntryKey(it.input.trim(), it.source.code, it.target.code) }
                .distinctUntilChanged()
                .flatMapLatest { key ->
                    if (key.text.isEmpty()) flowOf(null)
                    else historyRepository.observeEntry(key.source, key.target, key.text)
                }
                .collect { entry -> _uiState.update { it.copy(isFavorite = entry?.isFavorite == true) } }
        }
    }

    // ---------------------------------------------------------------------
    // Vstup
    // ---------------------------------------------------------------------

    fun onInputChange(text: String) {
        _uiState.update { it.copy(input = text.take(MAX_INPUT_LENGTH)) }
    }

    fun clearInput() {
        tts.stop()
        historySaveJob?.cancel()
        _uiState.update { it.copy(input = "", output = "", error = null, isTranslating = false) }
    }

    fun pasteText(text: String) {
        _uiState.update { state ->
            val combined = if (state.input.isBlank()) text else state.input.trimEnd() + " " + text
            state.copy(input = combined.take(MAX_INPUT_LENGTH))
        }
    }

    // ---------------------------------------------------------------------
    // Jazyky
    // ---------------------------------------------------------------------

    fun setSource(language: Language) {
        val state = _uiState.value
        if (language.code == state.source.code) return
        if (language.code == state.target.code) {
            swapLanguages()
            return
        }
        applyLanguages(language, state.target, state.input, state.output)
    }

    fun setTarget(language: Language) {
        val state = _uiState.value
        if (language.code == state.target.code) return
        if (language.code == state.source.code) {
            swapLanguages()
            return
        }
        applyLanguages(state.source, language, state.input, state.output)
    }

    /** Prohodí jazyky včetně již přeloženého textu. */
    fun swapLanguages() {
        val state = _uiState.value
        tts.stop()
        val hasOutput = state.output.isNotBlank() && state.error == null
        applyLanguages(
            source = state.target,
            target = state.source,
            input = if (hasOutput) state.output else state.input,
            output = if (hasOutput) state.input else ""
        )
    }

    fun loadFromHistory(entry: TranslationEntity) {
        tts.stop()
        applyLanguages(
            source = Languages.byCode(entry.sourceLang),
            target = Languages.byCode(entry.targetLang),
            input = entry.sourceText,
            output = entry.translatedText
        )
    }

    private fun applyLanguages(source: Language, target: Language, input: String, output: String) {
        preferences.sourceLanguage = source.code
        preferences.targetLanguage = target.code
        _uiState.update {
            it.copy(
                source = source,
                target = target,
                input = input,
                output = output,
                error = null,
                missingModels = computeMissing(source, target, it.downloadedCodes, it.modelsLoaded)
            )
        }
    }

    private fun computeMissing(
        source: Language,
        target: Language,
        downloaded: Set<String>,
        loaded: Boolean
    ): List<Language> {
        if (!loaded) return emptyList()
        return listOf(source, target)
            .distinctBy { it.code }
            .filter { it.code !in downloaded }
    }

    // ---------------------------------------------------------------------
    // Překlad
    // ---------------------------------------------------------------------

    private suspend fun performTranslation(request: TranslationRequest) {
        historySaveJob?.cancel()

        if (request.text.isEmpty()) {
            _uiState.update { it.copy(output = "", isTranslating = false, error = null) }
            return
        }
        if (!request.ready) {
            // Chybí model – UI zobrazí výzvu ke stažení.
            _uiState.update { it.copy(output = "", isTranslating = false, error = null) }
            return
        }

        _uiState.update { it.copy(isTranslating = true, error = null) }
        try {
            val result = translationRepository.translate(request.text, request.source, request.target)
            _uiState.update { it.copy(output = result, isTranslating = false, error = null) }
            scheduleHistorySave(request, result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val reason = e.localizedMessage ?: app.getString(R.string.msg_unknown_error)
            _uiState.update {
                it.copy(
                    isTranslating = false,
                    output = "",
                    error = app.getString(R.string.error_translation, reason)
                )
            }
            // Model mohl být mezitím smazán – aktualizujeme stav.
            modelRepository.refresh()
        }
    }

    /** Uloží překlad do historie, až uživatel na chvíli přestane psát. */
    private fun scheduleHistorySave(request: TranslationRequest, result: String) {
        historySaveJob?.cancel()
        historySaveJob = viewModelScope.launch {
            delay(HISTORY_SAVE_DELAY_MS)
            historyRepository.save(request.source, request.target, request.text, result, favorite = null)
        }
    }

    private fun saveHistoryNow() {
        val state = _uiState.value
        if (state.input.isBlank() || state.output.isBlank() || state.isTranslating || state.error != null) return
        historySaveJob?.cancel()
        historySaveJob = viewModelScope.launch {
            historyRepository.save(state.source.code, state.target.code, state.input.trim(), state.output, favorite = null)
        }
    }

    // ---------------------------------------------------------------------
    // Akce s výsledkem
    // ---------------------------------------------------------------------

    fun onCopied() {
        saveHistoryNow()
    }

    fun toggleFavorite() {
        val state = _uiState.value
        if (state.input.isBlank() || state.output.isBlank() || state.isTranslating || state.error != null) return
        val newValue = !state.isFavorite
        historySaveJob?.cancel()
        viewModelScope.launch {
            historyRepository.save(
                state.source.code,
                state.target.code,
                state.input.trim(),
                state.output,
                favorite = newValue
            )
            _messages.send(
                app.getString(if (newValue) R.string.msg_added_favorite else R.string.msg_removed_favorite)
            )
        }
    }

    fun speakOutput() {
        val state = _uiState.value
        speak(state.output, state.target)
        saveHistoryNow()
    }

    fun speakInput() {
        val state = _uiState.value
        speak(state.input, state.source)
    }

    private fun speak(text: String, language: Language) {
        if (tts.isSpeaking.value) {
            tts.stop()
            return
        }
        if (text.isBlank()) return
        val message = when (tts.speak(text, language.locale)) {
            TtsManager.SpeakResult.OK -> null
            TtsManager.SpeakResult.NOT_READY -> app.getString(R.string.tts_not_ready)
            TtsManager.SpeakResult.LANGUAGE_MISSING ->
                app.getString(R.string.tts_language_missing, language.displayName)
            TtsManager.SpeakResult.LANGUAGE_NOT_SUPPORTED ->
                app.getString(R.string.tts_language_not_supported, language.displayName)
            TtsManager.SpeakResult.ERROR -> app.getString(R.string.tts_error)
        }
        message?.let { _messages.trySend(it) }
    }

    // ---------------------------------------------------------------------
    // Stahování chybějících balíčků
    // ---------------------------------------------------------------------

    /** Jedním kliknutím stáhne všechny chybějící balíčky pro aktuální pár. */
    fun requestDownloadMissing() {
        val state = _uiState.value
        requestDownload(state.missingModels.filter { it.code !in state.downloadingCodes })
    }

    private fun requestDownload(languages: List<Language>) {
        if (languages.isEmpty()) return
        when (networkMonitor.currentNetworkType()) {
            NetworkType.NONE -> _messages.trySend(app.getString(R.string.msg_no_internet))
            NetworkType.METERED -> _uiState.update { it.copy(pendingCellularDownload = languages) }
            NetworkType.UNMETERED -> startDownload(languages)
        }
    }

    fun confirmCellularDownload() {
        val languages = _uiState.value.pendingCellularDownload ?: return
        _uiState.update { it.copy(pendingCellularDownload = null) }
        startDownload(languages)
    }

    fun dismissCellularDownload() {
        _uiState.update { it.copy(pendingCellularDownload = null) }
    }

    private fun startDownload(languages: List<Language>) {
        languages.forEach { language ->
            viewModelScope.launch {
                modelRepository.download(language.code)
                    .onSuccess {
                        _messages.send(app.getString(R.string.msg_model_downloaded, language.displayName))
                    }
                    .onFailure { e ->
                        val reason = e.localizedMessage ?: app.getString(R.string.msg_unknown_error)
                        _messages.send(
                            app.getString(R.string.msg_model_download_failed, language.displayName, reason)
                        )
                    }
            }
        }
    }

    override fun onCleared() {
        tts.shutdown()
        super.onCleared()
    }

    companion object {
        const val MAX_INPUT_LENGTH = 5000
        private const val DEBOUNCE_MS = 300L
        private const val HISTORY_SAVE_DELAY_MS = 1500L

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as PrekladacApp
                val container = app.container
                TranslatorViewModel(
                    app = app,
                    modelRepository = container.modelRepository,
                    translationRepository = container.translationRepository,
                    historyRepository = container.historyRepository,
                    preferences = container.preferences,
                    networkMonitor = container.networkMonitor,
                    tts = TtsManager(app)
                )
            }
        }
    }
}
