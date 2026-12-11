package com.cmt.app

import android.app.Application
import com.cmt.app.data.AppContainer
import com.cmt.app.data.ThemeMode
import org.maplibre.android.MapLibre

class CmtApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        ThemeMode.applySaved(this)
        // No API key and no account: MapLibre with free OpenStreetMap-based tiles.
        MapLibre.getInstance(this)
        container = AppContainer(this)
    }
}
