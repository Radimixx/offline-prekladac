package cz.offline.prekladac.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cz.offline.prekladac.PrekladacApp
import cz.offline.prekladac.data.HistoryRepository
import cz.offline.prekladac.data.db.TranslationEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HistoryTab { ALL, FAVORITES }

data class HistoryUiState(
    val tab: HistoryTab = HistoryTab.ALL,
    val items: List<TranslationEntity> = emptyList(),
    val loaded: Boolean = false,
    val showClearConfirm: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val tab = MutableStateFlow(HistoryTab.ALL)
    private val showClearConfirm = MutableStateFlow(false)

    private val items = tab.flatMapLatest { selected ->
        when (selected) {
            HistoryTab.ALL -> historyRepository.observeHistory()
            HistoryTab.FAVORITES -> historyRepository.observeFavorites()
        }
    }

    val uiState: StateFlow<HistoryUiState> = combine(tab, items, showClearConfirm) { selected, list, confirm ->
        HistoryUiState(tab = selected, items = list, loaded = true, showClearConfirm = confirm)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    fun selectTab(newTab: HistoryTab) {
        tab.value = newTab
    }

    fun toggleFavorite(entry: TranslationEntity) {
        viewModelScope.launch { historyRepository.setFavorite(entry.id, !entry.isFavorite) }
    }

    fun delete(entry: TranslationEntity) {
        viewModelScope.launch { historyRepository.delete(entry.id) }
    }

    fun requestClear() {
        showClearConfirm.value = true
    }

    fun dismissClear() {
        showClearConfirm.value = false
    }

    fun confirmClear() {
        showClearConfirm.value = false
        viewModelScope.launch { historyRepository.clearHistory() }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as PrekladacApp
                HistoryViewModel(app.container.historyRepository)
            }
        }
    }
}
