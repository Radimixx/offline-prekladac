package cz.offline.prekladac.di

import android.content.Context
import cz.offline.prekladac.data.AppPreferences
import cz.offline.prekladac.data.HistoryRepository
import cz.offline.prekladac.data.ModelRepository
import cz.offline.prekladac.data.TranslationRepository
import cz.offline.prekladac.data.db.AppDatabase
import cz.offline.prekladac.util.NetworkMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Ruční dependency injection – jedna instance pro celou aplikaci.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    /** Scope žijící po celou dobu běhu aplikace (stahování balíčků nepřeruší odchod z obrazovky). */
    val applicationScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }

    val preferences: AppPreferences by lazy { AppPreferences(appContext) }

    val networkMonitor: NetworkMonitor by lazy { NetworkMonitor(appContext) }

    val modelRepository: ModelRepository by lazy { ModelRepository(applicationScope) }

    val translationRepository: TranslationRepository by lazy { TranslationRepository() }

    val historyRepository: HistoryRepository by lazy { HistoryRepository(database) }
}
