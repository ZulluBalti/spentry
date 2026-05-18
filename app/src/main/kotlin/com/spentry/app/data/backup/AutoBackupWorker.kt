package com.spentry.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.spentry.app.data.settings.SettingsRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@HiltWorker
class AutoBackupWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val backup: BackupRepository,
    private val settings: SettingsRepository,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = runCatching {
        val uriStr = settings.settings.first().autoBackupUri ?: return@runCatching null
        val treeUri = Uri.parse(uriStr)
        val tree = DocumentFile.fromTreeUri(applicationContext, treeUri) ?: return@runCatching null
        if (!tree.canWrite()) return@runCatching null

        val nowInstant = Clock.System.now()
        val now = nowInstant.toLocalDateTime(TimeZone.currentSystemDefault())
        val stamp = "%04d%02d%02d-%02d%02d".format(
            now.year, now.monthNumber, now.dayOfMonth, now.hour, now.minute,
        )
        val name = "spentry-$stamp.json"

        val text = backup.exportJson()
        val file = tree.createFile("application/json", name) ?: return@runCatching null
        applicationContext.contentResolver.openOutputStream(file.uri, "w")?.use { os ->
            os.write(text.toByteArray(Charsets.UTF_8))
        }

        // Prune: keep newest MAX_KEEP files matching spentry-*.json
        val keepers = tree.listFiles()
            .filter { it.isFile && (it.name ?: "").startsWith("spentry-") && (it.name ?: "").endsWith(".json") }
            .sortedByDescending { it.lastModified() }
        keepers.drop(MAX_KEEP).forEach { it.delete() }

        settings.setLastAutoBackupEpochMillis(nowInstant.toEpochMilliseconds())
        true
    }.fold(
        onSuccess = { if (it != null) Result.success() else Result.success() },
        onFailure = { Result.retry() },
    )

    companion object {
        const val UNIQUE_NAME = "spentry.auto-backup"
        const val MAX_KEEP = 14
    }
}
