package online.dhiva404.dayora

import android.app.Application
import online.dhiva404.dayora.core.AppContainer

class DayoraApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        System.loadLibrary("sqlcipher")
        container = AppContainer(this)
    }
}