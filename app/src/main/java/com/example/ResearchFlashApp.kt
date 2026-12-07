package com.example

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.ResearchDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ResearchRepository
import com.example.worker.BackupIntegrityWorker
import java.util.concurrent.TimeUnit

class ResearchFlashApp : Application() {

    val database: ResearchDatabase by lazy { ResearchDatabase.getInstance(this) }
    val repository: ResearchRepository by lazy { ResearchRepository(database) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }

    override fun onCreate() {
        super.onCreate()
        schedulePeriodicBackupWorker()
    }

    private fun schedulePeriodicBackupWorker() {
        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<BackupIntegrityWorker>(12, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "research_flash_backup_integrity",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
