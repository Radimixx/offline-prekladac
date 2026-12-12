package cz.offline.prekladac

import android.app.Application
import cz.offline.prekladac.di.AppContainer

/**
 * Vlastní Application třída – drží jednoduchý ruční DI kontejner se singletony
 * (repozitáře, databáze, síťový monitor).
 */
class PrekladacApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
