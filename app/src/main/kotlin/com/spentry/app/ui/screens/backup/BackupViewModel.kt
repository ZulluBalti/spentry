package com.spentry.app.ui.screens.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.backup.AutoBackupScheduler
import com.spentry.app.data.backup.BackupRepository
import com.spentry.app.data.backup.CsvExporter
import com.spentry.app.data.backup.CsvImporter
import com.spentry.app.data.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BackupUiState(
    val autoBackupUri: String? = null,
    val lastAutoBackupEpochMillis: Long? = null,
    val busy: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class BackupViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    private val backup: BackupRepository,
    private val csvExporter: CsvExporter,
    private val csvImporter: CsvImporter,
    private val autoBackupScheduler: AutoBackupScheduler,
) : ViewModel() {

    val state: StateFlow<BackupUiState> = settings.settings
        .map {
            BackupUiState(
                autoBackupUri = it.autoBackupUri,
                lastAutoBackupEpochMillis = it.lastAutoBackupEpochMillis,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BackupUiState())

    private var busy = false
    private var snack: ((String) -> Unit)? = null
    fun bindSnack(handler: (String) -> Unit) { snack = handler }

    fun exportJson(target: Uri) = run {
        if (busy) return@run; busy = true
        viewModelScope.launch {
            runCatching {
                val text = backup.exportJson()
                context.contentResolver.openOutputStream(target, "w")?.use { it.write(text.toByteArray()) }
            }.also { busy = false }
                .onSuccess { snack?.invoke("Exported JSON backup") }
                .onFailure { snack?.invoke("Export failed: ${it.message}") }
        }
    }

    fun importJson(source: Uri) = run {
        if (busy) return@run; busy = true
        viewModelScope.launch {
            runCatching {
                val text = context.contentResolver.openInputStream(source)?.bufferedReader()?.use { it.readText() }
                    ?: error("Couldn't read file")
                backup.importJson(text)
            }.also { busy = false }
                .onSuccess { snack?.invoke("Restored from backup") }
                .onFailure { snack?.invoke("Restore failed: ${it.message}") }
        }
    }

    fun exportCsv(target: Uri) = run {
        if (busy) return@run; busy = true
        viewModelScope.launch {
            runCatching {
                val text = csvExporter.exportTransactionsCsv()
                context.contentResolver.openOutputStream(target, "w")?.use { it.write(text.toByteArray()) }
            }.also { busy = false }
                .onSuccess { snack?.invoke("Exported transactions to CSV") }
                .onFailure { snack?.invoke("Export failed: ${it.message}") }
        }
    }

    fun importCsv(source: Uri) = run {
        if (busy) return@run; busy = true
        viewModelScope.launch {
            runCatching {
                val text = context.contentResolver.openInputStream(source)?.bufferedReader()?.use { it.readText() }
                    ?: error("Couldn't read file")
                csvImporter.importTransactionsCsv(text)
            }.also { busy = false }
                .onSuccess { r ->
                    val msg = "Imported ${r.imported}, skipped ${r.skipped}" +
                        if (r.errors.isNotEmpty()) " · ${r.errors.first()}" else ""
                    snack?.invoke(msg)
                }
                .onFailure { snack?.invoke("Import failed: ${it.message}") }
        }
    }

    fun setAutoBackupFolder(uri: Uri) {
        // Persist read+write so we keep access across restarts.
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }
        viewModelScope.launch {
            settings.setAutoBackupUri(uri.toString())
            autoBackupScheduler.schedule()
            snack?.invoke("Auto-backup folder set")
        }
    }

    fun clearAutoBackup() {
        val current = state.value.autoBackupUri?.let(Uri::parse)
        if (current != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { context.contentResolver.releasePersistableUriPermission(current, flags) }
        }
        viewModelScope.launch {
            settings.setAutoBackupUri(null)
            autoBackupScheduler.cancel()
            snack?.invoke("Auto-backup disabled")
        }
    }

    fun runBackupNow() {
        autoBackupScheduler.runNow()
        snack?.invoke("Backup queued")
    }
}
