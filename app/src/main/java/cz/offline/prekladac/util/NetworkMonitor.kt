package cz.offline.prekladac.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

enum class NetworkType {
    /** Bez připojení. */
    NONE,
    /** Neměřené připojení (typicky Wi-Fi). */
    UNMETERED,
    /** Měřené připojení (typicky mobilní data). */
    METERED
}

/**
 * Zjišťuje typ aktuálního připojení, aby aplikace mohla upozornit
 * na stahování přes mobilní data.
 */
class NetworkMonitor(context: Context) {

    private val connectivityManager =
        context.getSystemService(ConnectivityManager::class.java)

    fun currentNetworkType(): NetworkType {
        val cm = connectivityManager ?: return NetworkType.NONE
        val network = cm.activeNetwork ?: return NetworkType.NONE
        val caps = cm.getNetworkCapabilities(network) ?: return NetworkType.NONE
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return NetworkType.NONE
        return if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) {
            NetworkType.UNMETERED
        } else {
            NetworkType.METERED
        }
    }
}
