package com.esgi.sounddeck

import android.app.Application
import com.esgi.sounddeck.data.AppContainer
import com.esgi.sounddeck.data.DefaultAppContainer

class SoundDeckApplication : Application() {

    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}