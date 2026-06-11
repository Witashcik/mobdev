package ru.witashcik.mobraz.chatlab

import android.app.Application
import ru.witashcik.mobraz.chatlab.data.AppContainer

class ChatApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
