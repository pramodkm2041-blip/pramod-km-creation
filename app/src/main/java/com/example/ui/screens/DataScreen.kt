package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.SpinRecordEntity
import com.example.domain.InputParser
import com.example.ui.components.PocketBadge
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusError
import com.example.ui.theme.TealPrimary
import kotlinx.coroutines.launch
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DataScreen(
    spins: List<SpinRecordEntity>,
    strings: AppStrings,
    onAddSingle: (String) -> Boolean,
    onAddBulk: (String) -> Boolean,
    onEditSpin: (SpinRecordEntity, String) -> Unit,
    onDeleteSpin: (Long) -> Unit,
    onUndoLast: () -> Unit,
    onClearAll: () -> Unit,
    onImportCsv: (String) -> Unit,
    onBuildCsv: () -> String,
    onBuildBackupJson: suspend () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onWritePdf: suspend (OutputStream) -> Boolean,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }

    var singleInput by remember { mutableStateOf("") }
    var bulkInput by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }

    var editingSpin by remember { mutableStateOf<SpinRecordEntity?>(null) }
    var editText by remember { mutableStateOf("") }
    var deletingSpinId by remember { mutableStateOf<Long?>(null) }
    var confirmClearAll by remember { mutableStateOf(false) }

    val csvImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (text != null) onImportCsv(text)
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(onBuildCsv().toByteArray(Charsets.UTF_8))
            }
            onNotify("Exported CSV dataset successfully")
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val ok = context.contentResolver.openOutputStream(uri)?.use { out ->
                    onWritePdf(out)
                } ?: false
                onNotify(if (ok) "PDF Statistical Report exported" else "Failed to generate PDF")
            }
        }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = onBuildBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                onNotify("Full SHA-256 database backup saved")
            }
        }
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (text != null) onRestoreBackupJson(text)
        }
    }

    val filteredSpins = remember(spins, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val reversed = spins.asReversed()
        if (q.isEmpty()) reversed
        else reversed.filter {
            it.number.toString() == q ||
                it.number.toString().contains(q) ||
                it.source.lowercase().contains(q)
        }
    }

    val bulkPreview = remember(bulkInput) { InputParser.parseSpinInput(bulkInput) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Single spin entry
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.historicalDataEntryTitle, style = MaterialTheme.typography.titleLarge, color = TealPrimary)
                        Text(
                            text = "Repeated roulette observations are valid and always preserved permanently in Room.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = singleInput,
                                onValueChange = { singleInput = it },
                                label = { Text(strings.enterSingleNumberHint) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("data_single_spin_input")
                            )
                            Button(
                                onClick = {
                                    if (onAddSingle(singleInput)) singleInput = ""
                                },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("data_add_single_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.addSpinButton)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onUndoLast,
                                modifier = Modifier.weight(1f).testTag("data_undo_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.undoLastButton)
                            }
                            OutlinedButton(
                                onClick = { confirmClearAll = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                                modifier = Modifier.weight(1f).testTag("data_clear_all_button")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.clearAllDataButton)
                            }
                        }
                    }
                }
            }

            // Bulk paste entry
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.bulkPasteLabel, style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = bulkInput,
                            onValueChange = { bulkInput = it },
                            placeholder = { Text(strings.bulkPasteHint) },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("data_bulk_input")
                        )
                        if (bulkInput.isNotBlank()) {
                            Text(
                                text = "Preview: ${bulkPreview.validNumbers.size} valid (0–36), ${bulkPreview.invalidTokens.size} invalid",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (bulkPreview.hasErrors) GoldAccent else TealPrimary
                            )
                        }
                        Button(
                            onClick = {
                                if (onAddBulk(bulkInput)) bulkInput = ""
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("data_import_bulk_button")
                        ) {
                            Text(strings.addBulkButton)
                        }
                    }
                }
            }

            // CSV, PDF, JSON Backup & Restore
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.databaseManagementTitle, style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilledTonalButton(onClick = { csvImportLauncher.launch(arrayOf("text/*", "text/csv")) }) {
                                Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.importCsvButton)
                            }
                            FilledTonalButton(onClick = { csvExportLauncher.launch("research_flash_spins.csv") }) {
                                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.exportCsvButton)
                            }
                            FilledTonalButton(onClick = { pdfExportLauncher.launch("research_flash_report.pdf") }) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.exportPdfButton)
                            }
                            OutlinedButton(onClick = { backupExportLauncher.launch("research_flash_backup.json") }) {
                                Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.backupDbButton)
                            }
                            OutlinedButton(onClick = { backupRestoreLauncher.launch(arrayOf("application/json")) }) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.restoreDbButton)
                            }
                        }
                    }
                }
            }

            // Search & Historical Spin List
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text(strings.searchHistoryHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("data_search_input")
                )
            }

            if (filteredSpins.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Text(
                            text = "No historical spins recorded yet. Enter 0–36 numbers above or import a CSV file.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(filteredSpins, key = { it.id }) { spin ->
                    Card(
                        shape = MaterialTheme.shapes.small,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PocketBadge(number = spin.number, size = 36.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Spin #${spin.id} • ${spin.source.uppercase()} (v${spin.datasetVersion})",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = dateFormat.format(Date(spin.timestamp)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                editingSpin = spin
                                editText = spin.number.toString()
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit spin #${spin.id}")
                            }
                            IconButton(onClick = { deletingSpinId = spin.id }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete spin #${spin.id}", tint = StatusError)
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit Dialog
    editingSpin?.let { target ->
        AlertDialog(
            onDismissRequest = { editingSpin = null },
            title = { Text("Edit Spin #${target.id}") },
            text = {
                OutlinedTextField(
                    value = editText,
                    onValueChange = { editText = it },
                    label = { Text("Number (0–36)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onEditSpin(target, editText)
                    editingSpin = null
                }) { Text(strings.confirmAction) }
            },
            dismissButton = {
                TextButton(onClick = { editingSpin = null }) { Text(strings.cancelAction) }
            }
        )
    }

    // Delete single spin confirmation
    deletingSpinId?.let { id ->
        AlertDialog(
            onDismissRequest = { deletingSpinId = null },
            title = { Text(strings.confirmDeleteTitle) },
            text = { Text("Permanently delete spin #$id and recalculate all historical statistics?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSpin(id)
                    deletingSpinId = null
                }) { Text(strings.confirmAction, color = StatusError) }
            },
            dismissButton = {
                TextButton(onClick = { deletingSpinId = null }) { Text(strings.cancelAction) }
            }
        )
    }

    // Clear all confirmation
    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            title = { Text(strings.confirmDeleteTitle) },
            text = { Text(strings.confirmDeleteMessage) },
            confirmButton = {
                TextButton(onClick = {
                    onClearAll()
                    confirmClearAll = false
                }) { Text(strings.confirmAction, color = StatusError) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAll = false }) { Text(strings.cancelAction) }
            }
        )
    }
}
