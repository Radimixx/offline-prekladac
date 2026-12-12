package cz.offline.prekladac.data

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateRemoteModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/** Stav offline jazykového balíčku. */
enum class ModelStatus {
    DOWNLOADED,
    NOT_DOWNLOADED,
    DOWNLOADING
}

fun statusFor(code: String, downloaded: Set<String>, downloading: Set<String>): ModelStatus = when {
    code in downloading -> ModelStatus.DOWNLOADING
    code in downloaded -> ModelStatus.DOWNLOADED
    else -> ModelStatus.NOT_DOWNLOADED
}

/**
 * Repozitář pro správu ML Kit překladových modelů (stažení, smazání, stav).
 * Jediný zdroj pravdy pro všechny obrazovky.
 */
class ModelRepository(
    private val applicationScope: CoroutineScope
) {
    private val modelManager: RemoteModelManager = RemoteModelManager.getInstance()

    private val _downloaded = MutableStateFlow<Set<String>>(emptySet())
    /** Kódy jazyků, jejichž modely jsou v zařízení. */
    val downloaded: StateFlow<Set<String>> = _downloaded.asStateFlow()

    private val _downloading = MutableStateFlow<Set<String>>(emptySet())
    /** Kódy jazyků, které se právě stahují. */
    val downloading: StateFlow<Set<String>> = _downloading.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    /** true po prvním načtení seznamu stažených modelů. */
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    init {
        applicationScope.launch { refresh() }
    }

    /** Znovu načte seznam stažených modelů z ML Kitu. */
    suspend fun refresh() {
        try {
            val models = modelManager.getDownloadedModels(TranslateRemoteModel::class.java).await()
            _downloaded.value = models.map { it.language }.toSet()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Seznam se nepodařilo načíst – ponecháme poslední známý stav.
        } finally {
            _isLoaded.value = true
        }
    }

    fun isDownloaded(code: String): Boolean = code in _downloaded.value

    /**
     * Stáhne jazykový model. Stahování běží v aplikačním scope, takže pokračuje
     * i po opuštění obrazovky. Souhlas se stahováním přes mobilní data řeší UI
     * před zavoláním této metody, proto zde Wi-Fi nevyžadujeme.
     */
    suspend fun download(code: String): Result<Unit> = applicationScope.async {
        if (code in _downloading.value) return@async Result.success(Unit)
        _downloading.update { it + code }
        try {
            val model = TranslateRemoteModel.Builder(code).build()
            val conditions = DownloadConditions.Builder().build()
            modelManager.download(model, conditions).await()
            refresh()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            _downloading.update { it - code }
        }
    }.await()

    /** Smaže stažený model a uvolní místo v zařízení. */
    suspend fun delete(code: String): Result<Unit> = applicationScope.async {
        try {
            val model = TranslateRemoteModel.Builder(code).build()
            modelManager.deleteDownloadedModel(model).await()
            refresh()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            refresh()
            Result.failure(e)
        }
    }.await()
}
