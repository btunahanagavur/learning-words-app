package com.kelimekarti.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

class KelimeKartiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppCompatDelegate.setDefaultNightMode(Prefs.getThemeMode(this))
    }
}
