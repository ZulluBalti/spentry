package com.spentry.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.spentry.app.data.backup.AutoBackupScheduler
import com.spentry.app.data.db.DbInitializer
import com.spentry.app.data.settings.SettingsRepository
import com.spentry.app.data.work.RecurringScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class SpentryApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var dbInitializer: DbInitializer
    @Inject lateinit var recurringScheduler: RecurringScheduler
    @Inject lateinit var autoBackupScheduler: AutoBackupScheduler
    @Inject lateinit var settings: SettingsRepository

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        dbInitializer.init()
        recurringScheduler.schedule()
        recurringScheduler.runNow()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            if (settings.settings.first().autoBackupUri != null) {
                autoBackupScheduler.schedule()
            }
        }
    }
}
