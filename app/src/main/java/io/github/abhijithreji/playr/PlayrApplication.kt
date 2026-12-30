package io.github.abhijithreji.playr

import android.app.Application
import io.github.abhijithreji.playr.di.AppContainer

class PlayrApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
