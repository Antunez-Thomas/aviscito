package com.example.aviscito.data

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

actual fun getDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> {
    return Room.databaseBuilder(
        AndroidApp.context,
        AppDatabase::class.java,
        "pills.db"
    ).setDriver(BundledSQLiteDriver())
}
