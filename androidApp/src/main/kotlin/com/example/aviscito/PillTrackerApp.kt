package com.example.aviscito

import android.app.Application
import com.example.aviscito.data.AndroidApp
import com.example.aviscito.data.getAppDatabase
import com.example.aviscito.reminders.ReminderController

class PillTrackerApp : Application() {
    val database by lazy { getAppDatabase() }
    internal val reminders by lazy { ReminderController(this, database.pillDao()) }

    override fun onCreate() {
        super.onCreate()
        AndroidApp.context = this
    }
}
