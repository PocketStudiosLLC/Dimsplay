package com.pocketstudios.dimsplay

import android.app.Application
import com.pocketstudios.dimsplay.data.DimPrefs
import com.pocketstudios.dimsplay.data.DimState

class DimsplayApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val prefs = DimPrefs(this)
        prefs.removeLegacyKeys()
        DimState.setLevel(prefs.level)
        DimState.setFilter(prefs.filter)
        DimState.setFilterStrength(prefs.filterStrength)
        DimState.setExtraDark(prefs.extraDark)
    }
}
