package com.assetguard.app

import android.app.Application
import androidx.room.Room
import com.assetguard.app.data.AssetGuardDatabase
import com.assetguard.app.data.AssetRepository
import com.assetguard.app.data.FirebaseAssetSync
import com.google.firebase.database.FirebaseDatabase

class AssetGuardApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching { FirebaseDatabase.getInstance().setPersistenceEnabled(true) }
    }

    val database: AssetGuardDatabase by lazy {
        Room.databaseBuilder(this, AssetGuardDatabase::class.java, "asset_guard.db")
            .fallbackToDestructiveMigration()
            .build()
    }

    val repository: AssetRepository by lazy {
        AssetRepository(database.assetDao(), firebaseSync = FirebaseAssetSync())
    }
}
