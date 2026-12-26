package com.example

import android.app.Application
import com.example.data.local.AlphaBoothDatabase
import com.example.data.local.SettingsRepository
import com.example.data.repository.BoothRepository
import com.example.media.PhotoboothCompositor
import com.example.print.AutoPrintManager

class AlphaBoothApp : Application() {
    lateinit var database: AlphaBoothDatabase
        private set
    lateinit var boothRepository: BoothRepository
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var compositor: PhotoboothCompositor
        private set
    lateinit var printManager: AutoPrintManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = AlphaBoothDatabase.getInstance(this)
        boothRepository = BoothRepository(database.templateDao(), database.sessionDao())
        settingsRepository = SettingsRepository(this)
        compositor = PhotoboothCompositor(this)
        printManager = AutoPrintManager()
    }
}
