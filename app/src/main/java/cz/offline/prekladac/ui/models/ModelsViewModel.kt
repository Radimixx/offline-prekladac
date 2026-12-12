package cz.offline.prekladac.ui.models

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cz.offline.prekladac.PrekladacApp
import cz.offline.prekladac.R
import cz.offline.prekladac.data.Language
import cz.offline.prekladac.data.Languages
import cz.offline.prekladac.data.ModelRepository
import cz.offline.prekladac.data.ModelStatus
import cz.offline.prekladac.data.statusFor
import cz.offline.prekladac.util.NetworkMonitor
import cz.offline.prekladac.util.NetworkType
import cz.offline.prekladac.util.normalizedForSearch
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LanguageModelItem(
    val language: Language,
    val status: ModelStatus
)

data class ModelsUiState(
    val downloaded: List<LanguageModelItem> = emptyList(),
    val available: List<LanguageModelItem> = emptyList(),
    val query: String = "",
    val loaded: Boolean = false,
    val downloadedCount: Int = 0,
    val totalCount: Int = 0,
    val pendingCellularDownload: Language? = null,
    val pendingDelete: Language? = null
)

private data class ModelsDialogs(
    val cellular: Language? = null,
    val delete: Language? = null
)

class ModelsViewModel(
    private val app: Application,
    private val modelRepository: ModelRepository,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val dialogs = MutableStateFlow(ModelsDialogs())

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    val uiState: StateFlow<ModelsUiState> = combine(
        modelRepository.downloaded,
        modelRepository.downloading,
        modelRepository.isLoaded,
        query,
        dialogs
    ) { downloaded, downloading, loaded, currentQuery, currentDialogs ->
        val normalized = currentQuery.normalizedForSearch()
        val items = Languages.all
            .filter {
                normalized.isEmpty() ||
                    it.displayName.normalizedForSearch().contains(normalized) ||
                    it.code.equals(currentQuery.trim(), ignoreCase = true)
            }
            .map { LanguageModelItem(it, statusFor(it.code, downloaded, downloading)) }

        ModelsUiState(
            downloaded = items.filter { it.status == ModelStatus.DOWNLOADED },
            available = items.filter { it.status != ModelStatus.DOWNLOADED },
            query = currentQuery,
            loaded = loaded,
            downloadedCount = Languages.all.count { it.code in downloaded },
            totalCount = Languages.all.size,
            pendingCellularDownload = currentDialogs.cellular,
            pendingDelete = currentDialogs.delete
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ModelsUiState()
    )

    fun refresh() {
        viewModelScope.launch { modelRepository.refresh() }
    }

    fun onQueryChange(value: String) {
        query.value = value
    }

    // --- Stahování -------------------------------------------------------

    fun download(language: Language) {
        when (networkMonitor.currentNetworkType()) {
            NetworkType.NONE -> _messages.trySend(app.getString(R.string.msg_no_internet))
            NetworkType.METERED -> dialogs.update { it.copy(cellular = language) }
            NetworkType.UNMETERED -> startDownload(language)
        }
    }

    fun confirmCellularDownload() {
        val language = dialogs.value.cellular ?: return
        dialogs.update { it.copy(cellular = null) }
        startDownload(language)
    }

    fun dismissCellularDownload() {
        dialogs.update { it.copy(cellular = null) }
    }

    private fun startDownload(language: Language) {
        viewModelScope.launch {
            modelRepository.download(language.code)
                .onSuccess {
                    _messages.send(app.getString(R.string.msg_model_downloaded, language.displayName))
                }
                .onFailure { e ->
                    val reason = e.localizedMessage ?: app.getString(R.string.msg_unknown_error)
                    _messages.send(app.getString(R.string.msg_model_download_failed, language.displayName, reason))
                }
        }
    }

    // --- Mazání ----------------------------------------------------------

    fun requestDelete(language: Language) {
        dialogs.update { it.copy(delete = language) }
    }

    fun dismissDelete() {
        dialogs.update { it.copy(delete = null) }
    }

    fun confirmDelete() {
        val language = dialogs.value.delete ?: return
        dialogs.update { it.copy(delete = null) }
        viewModelScope.launch {
            modelRepository.delete(language.code)
                .onSuccess {
                    _messages.send(app.getString(R.string.msg_model_deleted, language.displayName))
                }
                .onFailure { e ->
                    val reason = e.localizedMessage ?: app.getString(R.string.msg_unknown_error)
                    _messages.send(app.getString(R.string.msg_model_delete_failed, language.displayName, reason))
                }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as PrekladacApp
                ModelsViewModel(
                    app = app,
                    modelRepository = app.container.modelRepository,
                    networkMonitor = app.container.networkMonitor
                )
            }
        }
    }
}
