package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.export.CsvBackupManager
import com.example.data.local.ResearchDatabase
import com.example.data.repository.ResearchRepository
import com.example.domain.RouletteConstants
import java.io.File

class BackupIntegrityWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val db = ResearchDatabase.getInstance(applicationContext)
            val repo = ResearchRepository(db)
            val bundle = repo.getFullBackupData()

            // Verify pocket range integrity (0..36)
            val invalidCount = bundle.spins.count { !RouletteConstants.isValidPocket(it.number) }
            if (invalidCount > 0) {
                Log.w("BackupIntegrityWorker", "Detected $invalidCount invalid spin records")
            }

            val backupsDir = File(applicationContext.filesDir, "backups").apply { mkdirs() }
            val autoBackupFile = File(backupsDir, "auto_backup.json")
            val json = CsvBackupManager.exportFullBackupJson(bundle)
            autoBackupFile.writeText(json, Charsets.UTF_8)

            Result.success()
        } catch (e: Exception) {
            Log.e("BackupIntegrityWorker", "Periodic backup/integrity check failed", e)
            Result.retry()
        }
    }
}
