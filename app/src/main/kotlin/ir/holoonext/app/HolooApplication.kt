package ir.holoonext.app

import android.app.Application
import ir.holoonext.app.core.notification.ReminderWorker
import ir.holoonext.app.data.local.AppPreferences
import ir.holoonext.app.data.local.HolooDatabase
import ir.holoonext.app.data.local.SeedData
import ir.holoonext.app.data.repository.FinanceRepository
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: HolooDatabase = HolooDatabase.create(application)
    val preferences: AppPreferences = AppPreferences(application)
    val repository: FinanceRepository = FinanceRepository(database)
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        appScope.launch {
            SeedData.ensureSeeded(database)
        }
    }
}

class HolooApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderWorker.ensureChannels(this)
        ReminderWorker.schedule(this)
        container.appScope.launch {
            cleanStaleExportCache(this@HolooApplication)
        }
    }

    companion object {
        fun cleanStaleExportCache(context: android.content.Context, maxAgeMillis: Long = 3_600_000L) {
            val cutoff = System.currentTimeMillis() - maxAgeMillis
            listOf("exports", "backups").forEach { dirName ->
                runCatching {
                    val dir = File(context.cacheDir, dirName)
                    if (dir.isDirectory) {
                        dir.listFiles()?.forEach { f ->
                            if (f.isFile && f.lastModified() < cutoff) f.delete()
                        }
                    }
                }
            }
        }
    }
}
