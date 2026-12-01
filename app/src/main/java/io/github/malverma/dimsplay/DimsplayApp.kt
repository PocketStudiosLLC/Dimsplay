package io.github.malverma.dimsplay

import android.app.Application
import io.github.malverma.dimsplay.ads.Ads
import io.github.malverma.dimsplay.data.DimPrefs
import io.github.malverma.dimsplay.data.DimState

class DimsplayApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val prefs = DimPrefs(this)
        prefs.removeLegacyKeys()
        DimState.setLevel(prefs.level)
        DimState.setFilter(prefs.filter)
        DimState.setFilterStrength(prefs.filterStrength)
        DimState.setExtraDark(prefs.extraDark)
        Ads.initialize(this)
    }
}
