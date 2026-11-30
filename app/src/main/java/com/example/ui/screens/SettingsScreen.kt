package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.entity.CatalogueUpdateLogEntity
import com.example.data.local.entity.DealerSettingsEntity
import com.example.data.local.entity.QuotationLayoutStyle
import com.example.data.remote.CatalogueSyncProgress
import com.example.data.repository.CatalogueStatusSnapshot
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldContainer
import com.example.util.IndianCurrencyFormatter
import com.example.util.RestoreMode
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: DealerSettingsEntity,
    manufacturerCount: Int,
    catalogueStatus: CatalogueStatusSnapshot,
    syncProgress: CatalogueSyncProgress,
    updateLogs: List<CatalogueUpdateLogEntity>,
    isBackupBusy: Boolean,
    onSaveSettings: (DealerSettingsEntity) -> Unit,
    onUpdateLogo: (Uri) -> Unit,
    onRemoveLogo: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenVehicleCatalogue: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onRestoreBackup: (Uri, RestoreMode) -> Unit
) {
    var showroomName by remember(settings.showroomName) { mutableStateOf(settings.showroomName) }
    var address by remember(settings.address) { mutableStateOf(settings.address) }
    var mobile by remember(settings.mobile) { mutableStateOf(settings.mobile) }
    var email by remember(settings.email) { mutableStateOf(settings.email) }
    var terms by remember(settings.defaultTerms) { mutableStateOf(settings.defaultTerms) }
    var validityDays by remember(settings.defaultValidityDays) { mutableStateOf(settings.defaultValidityDays.toString()) }
    var followUpDays by remember(settings.defaultFollowUpDays) { mutableStateOf(settings.defaultFollowUpDays.toString()) }
    var defaultShowFinance by remember(settings.defaultShowFinance) { mutableStateOf(settings.defaultShowFinance) }
    var defaultLayout by remember(settings.defaultLayout) {
        mutableStateOf(
            runCatching { QuotationLayoutStyle.valueOf(settings.defaultLayout) }
                .getOrDefault(QuotationLayoutStyle.CLASSIC)
        )
    }

    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(settings) {
        showroomName = settings.showroomName
        address = settings.address
        mobile = settings.mobile
        email = settings.email
        terms = settings.defaultTerms
        validityDays = settings.defaultValidityDays.toString()
        followUpDays = settings.defaultFollowUpDays.toString()
        defaultShowFinance = settings.defaultShowFinance
        defaultLayout = runCatching { QuotationLayoutStyle.valueOf(settings.defaultLayout) }
            .getOrDefault(QuotationLayoutStyle.CLASSIC)
    }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let(onUpdateLogo) }
    )

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
        onResult = { uri -> uri?.let(onExportBackup) }
    )

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                pendingRestoreUri = uri
            }
        }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text("Dealer & App Settings", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "All settings and records stay locally on this phone — no online dealer account required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. Showroom Profile
            item {
                SettingsSectionCard(title = "Showroom Profile & Logo") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val logoFile = if (settings.logoPath.isNotBlank()) File(settings.logoPath) else null
                        if (logoFile != null && logoFile.exists()) {
                            AsyncImage(
                                model = logoFile,
                                contentDescription = "Showroom Logo",
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(32.dp))
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Select Logo")
                            }
                            if (settings.logoPath.isNotBlank()) {
                                TextButton(onClick = onRemoveLogo) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Remove Logo", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = showroomName,
                        onValueChange = { showroomName = it },
                        label = { Text("Showroom Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_showroom_name")
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Showroom Address") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(15) },
                        label = { Text("Showroom Mobile Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email (Optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 2. Quotation & Follow-up Defaults
            item {
                SettingsSectionCard(title = "Quotation & Follow-up Defaults") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = validityDays,
                            onValueChange = { validityDays = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Validity (Days)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = followUpDays,
                            onValueChange = { followUpDays = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Follow-up (Days)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Default PDF Layout", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuotationLayoutStyle.entries.forEach { layout ->
                            FilterChip(
                                selected = defaultLayout == layout,
                                onClick = { defaultLayout = layout },
                                label = { Text(layout.name.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show Finance / EMI by Default", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Can always be toggled per quotation.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = defaultShowFinance, onCheckedChange = { defaultShowFinance = it })
                    }

                    OutlinedTextField(
                        value = terms,
                        onValueChange = { terms = it },
                        label = { Text("Default Quotation Terms & Conditions") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onSaveSettings(
                                settings.copy(
                                    showroomName = showroomName.trim().ifBlank { "SVANAM Motors" },
                                    address = address.trim(),
                                    mobile = mobile.trim(),
                                    email = email.trim(),
                                    defaultTerms = terms.trim(),
                                    defaultValidityDays = validityDays.toIntOrNull()?.coerceIn(1, 90) ?: 7,
                                    defaultFollowUpDays = followUpDays.toIntOrNull()?.coerceIn(1, 30) ?: 3,
                                    defaultLayout = defaultLayout.name,
                                    defaultShowFinance = defaultShowFinance
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("settings_save_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Dealer Settings")
                    }
                }
            }

            // 3. Online-First Two-Wheeler Catalogue Updates (15-Day Automatic + Manual Controls)
            item {
                val displayBrands = if (catalogueStatus.manufacturerCount > 0) catalogueStatus.manufacturerCount else manufacturerCount
                val lastCheckedText = catalogueStatus.lastCheckedMillis?.let {
                    IndianCurrencyFormatter.formatDateTime(it)
                } ?: "Not checked yet"
                val lastSuccessText = catalogueStatus.lastSuccessfulUpdateMillis?.let {
                    IndianCurrencyFormatter.formatDate(it)
                } ?: "Not updated yet"
                val latestOnlineText = catalogueStatus.latestRemoteVersion?.let { "v$it" } ?: "Not checked yet"
                val hasError = catalogueStatus.lastErrorMessage.isNotBlank() || syncProgress.isError

                SettingsSectionCard(title = "Catalogue Update ($displayBrands Brands)") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Local Version", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(
                                    text = if (catalogueStatus.catalogueVersion > 0) "v${catalogueStatus.catalogueVersion}" else "Not installed",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.testTag("settings_local_catalogue_version")
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Latest Online", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                Text(
                                    text = latestOnlineText,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.testTag("settings_remote_catalogue_version")
                                )
                            }
                        }
                    }

                    Text(
                        text = "Last checked: $lastCheckedText",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.testTag("settings_last_checked_text")
                    )
                    Text(
                        text = "Last successful update: $lastSuccessText",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.testTag("settings_last_success_text")
                    )
                    Text(
                        text = "Automatic check runs every 15 days when internet is connected. Dealer entries, quotations, customers, and prices stay safely on this phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (catalogueStatus.modelCount > 0) {
                        Text(
                            text = "Stored locally: ${catalogueStatus.manufacturerCount} Brands • ${catalogueStatus.modelCount} Models • ${catalogueStatus.variantCount} Variants • ${catalogueStatus.colourCount} Colours",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (syncProgress.isRunning) {
                        val frac = syncProgress.progressFraction
                        if (frac != null) {
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .testTag("settings_update_progress")
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .testTag("settings_update_progress")
                            )
                        }
                        Text(
                            text = syncProgress.stageLabel.ifBlank { "Checking for catalogue updates..." },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        val displayStatus = if (catalogueStatus.lastErrorMessage.isNotBlank()) {
                            catalogueStatus.lastErrorMessage
                        } else {
                            catalogueStatus.statusMessage
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (hasError) MaterialTheme.colorScheme.errorContainer else VerifiedEmeraldContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = displayStatus,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = if (hasError) MaterialTheme.colorScheme.onErrorContainer else VerifiedEmerald,
                                modifier = Modifier
                                    .padding(12.dp)
                                    .testTag("settings_update_status_text")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onCheckForUpdates,
                            enabled = !syncProgress.isRunning,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_check_updates_button")
                        ) {
                            Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (syncProgress.isRunning) "Checking..." else "Check for Updates", maxLines = 1)
                        }
                        if (hasError && !syncProgress.isRunning) {
                            OutlinedButton(
                                onClick = onCheckForUpdates,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("settings_retry_update_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Retry")
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenVehicleCatalogue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_open_catalogue_button")
                    ) {
                        Icon(Icons.Default.TwoWheeler, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Manage Vehicle Catalogue")
                    }

                    if (updateLogs.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Catalogue Update History", style = MaterialTheme.typography.labelMedium)
                        updateLogs.take(4).forEach { log ->
                            Text(
                                text = "• ${IndianCurrencyFormatter.formatDateTime(log.timestampMillis)}: ${log.summary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 4. Local Backup & Restore (Android File Picker)
            item {
                SettingsSectionCard(title = "Backup & Restore (Local File)") {
                    Text(
                        text = "Export all quotations, customers, follow-ups, dealer settings, and local photos to a single ZIP file, or restore from an exported backup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                exportBackupLauncher.launch("SVANAM_Motors_Backup_$stamp.zip")
                            },
                            enabled = !isBackupBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_export_backup_button")
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export")
                        }
                        OutlinedButton(
                            onClick = {
                                restoreBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                            },
                            enabled = !isBackupBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_restore_backup_button")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                }
            }

            // 5. About SVANAM SOFTS
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("SVANAM Motors", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Developed by SVANAM SOFTS", style = MaterialTheme.typography.bodyMedium)
                        Text("Contact: 6360953674 • Vijayapur, Karnataka, India", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    // Restore Mode Confirmation Dialog (Prevents accidental overwriting!)
    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text("Restore Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose how to restore data from the selected backup file:")
                    Text(
                        text = "• Merge (Recommended): Keeps all your current quotations & customers and adds missing records from the backup.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• Replace All: Clears current quotations, customers, and follow-ups on this device and replaces them with the backup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            onRestoreBackup(uri, RestoreMode.MERGE_KEEP_EXISTING)
                            pendingRestoreUri = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Merge & Keep Existing") }
                    OutlinedButton(
                        onClick = {
                            onRestoreBackup(uri, RestoreMode.REPLACE_ALL)
                            pendingRestoreUri = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Replace Existing Records", color = MaterialTheme.colorScheme.error) }
                    TextButton(
                        onClick = { pendingRestoreUri = null },
                        modifier = Modifier.align(Alignment.End)
                    ) { Text("Cancel") }
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}
