package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SvanamApplication
import com.example.data.local.entity.CatalogueUpdateLogEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.DealerSettingsEntity
import com.example.data.local.entity.FollowUpEntity
import com.example.data.local.entity.FollowUpStatus
import com.example.data.local.entity.QuotationEntity
import com.example.data.remote.CatalogueSyncOutcome
import com.example.data.remote.CatalogueSyncProgress
import com.example.data.remote.CatalogueSyncScheduler
import com.example.data.repository.CatalogueStatusSnapshot
import com.example.util.BackupRestoreManager
import com.example.util.LocalMediaStorage
import com.example.util.RestoreMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class ActionBannerMessage(
    val text: String,
    val isError: Boolean = false
)

enum class InitialSetupStage {
    CHECKING,
    NEEDS_INITIAL_DOWNLOAD,
    DOWNLOAD_CONFIRMED,
    READY
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SvanamApplication
    private val db = app.database
    val repository = app.repository
    private val syncManager = app.syncManager

    val dealerSettings: StateFlow<DealerSettingsEntity> = repository.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DealerSettingsEntity())

    val allQuotations: StateFlow<List<QuotationEntity>> = repository.observeAllQuotations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentQuotations: StateFlow<List<QuotationEntity>> = repository.observeRecentQuotations(6)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalQuotationCount: StateFlow<Int> = repository.observeTotalQuotationCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val monthQuotationCount: StateFlow<Int> = repository.observeMonthQuotationCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val pendingFollowUps: StateFlow<List<FollowUpEntity>> = repository.observePendingFollowUps()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allFollowUps: StateFlow<List<FollowUpEntity>> = repository.observeAllFollowUps()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingFollowUpCount: StateFlow<Int> = repository.observePendingFollowUpCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val activeCustomers: StateFlow<List<CustomerEntity>> = repository.observeActiveCustomers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val catalogueUpdateLogs: StateFlow<List<CatalogueUpdateLogEntity>> = repository.observeUpdateLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncProgress: StateFlow<CatalogueSyncProgress> = syncManager.progress

    private val _catalogueStatus = MutableStateFlow(CatalogueStatusSnapshot())
    val catalogueStatus: StateFlow<CatalogueStatusSnapshot> = _catalogueStatus.asStateFlow()

    private val _setupStage = MutableStateFlow(InitialSetupStage.CHECKING)
    val setupStage: StateFlow<InitialSetupStage> = _setupStage.asStateFlow()

    private val _isBackupBusy = MutableStateFlow(false)
    val isBackupBusy: StateFlow<Boolean> = _isBackupBusy.asStateFlow()

    private val _bannerMessage = MutableStateFlow<ActionBannerMessage?>(null)
    val bannerMessage: StateFlow<ActionBannerMessage?> = _bannerMessage.asStateFlow()

    init {
        viewModelScope.launch {
            db.ensureSettingsInitialized()
            runCatching { CatalogueSyncScheduler.ensurePeriodicSyncScheduled(app) }
            val status = repository.getLocalCatalogueStatus()
            _catalogueStatus.value = status

            if (!status.initialCatalogueDownloaded || status.manufacturerCount == 0) {
                _setupStage.value = InitialSetupStage.NEEDS_INITIAL_DOWNLOAD
                startInitialCatalogueDownload()
            } else {
                _setupStage.value = InitialSetupStage.READY
                val settings = repository.getSettingsOnce()
                val isOnline = app.connectivityChecker.isInternetAvailable()
                if (CatalogueSyncScheduler.isStartupUpdateCheckDue(settings, System.currentTimeMillis(), isOnline)) {
                    runBackgroundStartupCheck()
                }
            }
        }
    }

    fun startInitialCatalogueDownload() {
        viewModelScope.launch {
            _setupStage.value = InitialSetupStage.NEEDS_INITIAL_DOWNLOAD
            val outcome = syncManager.syncCatalogue(isInitialSetup = true, forceDownloadIfSameVersion = false)
            _catalogueStatus.value = repository.getLocalCatalogueStatus()
            when (outcome) {
                is CatalogueSyncOutcome.Updated -> {
                    _setupStage.value = InitialSetupStage.DOWNLOAD_CONFIRMED
                }
                is CatalogueSyncOutcome.AlreadyUpToDate -> {
                    _setupStage.value = if (_catalogueStatus.value.manufacturerCount > 0) {
                        InitialSetupStage.DOWNLOAD_CONFIRMED
                    } else {
                        InitialSetupStage.NEEDS_INITIAL_DOWNLOAD
                    }
                }
                is CatalogueSyncOutcome.NoInternet,
                is CatalogueSyncOutcome.Failed -> {
                    _setupStage.value = InitialSetupStage.NEEDS_INITIAL_DOWNLOAD
                }
            }
        }
    }

    fun completeInitialSetup() {
        viewModelScope.launch {
            val refreshed = repository.getLocalCatalogueStatus()
            _catalogueStatus.value = refreshed
            if (refreshed.initialCatalogueDownloaded && refreshed.manufacturerCount > 0) {
                _setupStage.value = InitialSetupStage.READY
            }
        }
    }

    private suspend fun runBackgroundStartupCheck() {
        val outcome = syncManager.syncCatalogue(isInitialSetup = false, forceDownloadIfSameVersion = false)
        _catalogueStatus.value = repository.getLocalCatalogueStatus()
        if (outcome is CatalogueSyncOutcome.Updated) {
            _bannerMessage.value = ActionBannerMessage(
                "Vehicle catalogue updated automatically to v${outcome.appliedVersion}."
            )
        }
    }

    fun checkForCatalogueUpdatesManually() {
        if (syncProgress.value.isRunning) return
        viewModelScope.launch {
            val outcome = syncManager.syncCatalogue(isInitialSetup = false, forceDownloadIfSameVersion = false)
            _catalogueStatus.value = repository.getLocalCatalogueStatus()
            when (outcome) {
                is CatalogueSyncOutcome.Updated -> {
                    _bannerMessage.value = ActionBannerMessage(
                        "Catalogue updated to v${outcome.appliedVersion} (${outcome.manufacturerCount} brands, ${outcome.modelCount} models)."
                    )
                }
                is CatalogueSyncOutcome.AlreadyUpToDate -> {
                    _bannerMessage.value = ActionBannerMessage(
                        "Your vehicle catalogue is already up to date."
                    )
                }
                is CatalogueSyncOutcome.NoInternet -> {
                    _bannerMessage.value = ActionBannerMessage(outcome.userMessage, isError = true)
                }
                is CatalogueSyncOutcome.Failed -> {
                    _bannerMessage.value = ActionBannerMessage(outcome.userMessage, isError = true)
                }
            }
        }
    }

    fun refreshCatalogueStatus() {
        viewModelScope.launch {
            _catalogueStatus.value = repository.getLocalCatalogueStatus()
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showMessage(text: String, isError: Boolean = false) {
        _bannerMessage.value = ActionBannerMessage(text, isError)
    }

    fun saveDealerSettings(settings: DealerSettingsEntity) {
        viewModelScope.launch {
            repository.saveSettings(settings)
            _bannerMessage.value = ActionBannerMessage("Showroom settings saved locally.")
        }
    }

    fun updateDealerLogoFromUri(uri: Uri) {
        viewModelScope.launch {
            val savedPath = LocalMediaStorage.saveOptimizedImageFromUri(app, uri, "dealer_logo", 512)
            if (savedPath != null) {
                val current = repository.getSettingsOnce()
                if (current.logoPath.isNotBlank()) {
                    LocalMediaStorage.deleteLocalFileIfInternal(app, current.logoPath)
                }
                repository.saveSettings(current.copy(logoPath = savedPath))
                _bannerMessage.value = ActionBannerMessage("Showroom logo updated.")
            } else {
                _bannerMessage.value = ActionBannerMessage("Could not load selected logo image.", isError = true)
            }
        }
    }

    fun removeDealerLogo() {
        viewModelScope.launch {
            val current = repository.getSettingsOnce()
            LocalMediaStorage.deleteLocalFileIfInternal(app, current.logoPath)
            repository.saveSettings(current.copy(logoPath = ""))
            _bannerMessage.value = ActionBannerMessage("Showroom logo removed.")
        }
    }

    fun exportBackup(destUri: Uri) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            try {
                val result = BackupRestoreManager.exportBackupToUri(app, db, destUri)
                result.onSuccess { summary ->
                    _bannerMessage.value = ActionBannerMessage(
                        "Backup exported: ${summary.quotationsCount} quotations, ${summary.customersCount} customers, ${summary.mediaFilesCount} photos."
                    )
                }.onFailure { err ->
                    _bannerMessage.value = ActionBannerMessage(
                        "Backup export failed: ${err.message ?: "Unknown error"}",
                        isError = true
                    )
                }
            } finally {
                _isBackupBusy.value = false
            }
        }
    }

    fun restoreBackup(sourceUri: Uri, mode: RestoreMode) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            try {
                val result = BackupRestoreManager.restoreBackupFromUri(app, db, sourceUri, mode)
                result.onSuccess { summary ->
                    _bannerMessage.value = ActionBannerMessage(
                        "Restore complete: ${summary.quotationsCount} quotations, ${summary.customersCount} customers, ${summary.followUpsCount} follow-ups restored."
                    )
                }.onFailure { err ->
                    _bannerMessage.value = ActionBannerMessage(
                        "Restore failed: ${err.message ?: "Invalid backup file"}",
                        isError = true
                    )
                }
            } finally {
                _isBackupBusy.value = false
            }
        }
    }

    fun updateFollowUpStatus(
        followUp: FollowUpEntity,
        status: FollowUpStatus,
        rescheduleDays: Int? = null,
        notes: String = followUp.notes
    ) {
        viewModelScope.launch {
            repository.updateFollowUpStatus(followUp, status, rescheduleDays, notes)
            val msg = if (rescheduleDays != null) {
                "Follow-up rescheduled for $rescheduleDays days from today."
            } else {
                "Marked ${followUp.customerName} as ${status.label}."
            }
            _bannerMessage.value = ActionBannerMessage(msg)
        }
    }

    fun closeRecordWithPrivacyChoice(
        followUp: FollowUpEntity,
        finalStatus: FollowUpStatus,
        keepAnonymizedHistory: Boolean
    ) {
        viewModelScope.launch {
            repository.closeRecordAndRemovePersonalData(followUp, finalStatus, keepAnonymizedHistory)
            _bannerMessage.value = ActionBannerMessage(
                if (keepAnonymizedHistory) {
                    "Personal data removed; anonymized quotation totals retained."
                } else {
                    "Record and customer personal data deleted from device."
                }
            )
        }
    }

    fun scheduleFollowUp(quotation: QuotationEntity, daysFromNow: Int) {
        viewModelScope.launch {
            repository.scheduleFollowUpForQuotation(quotation, daysFromNow)
            _bannerMessage.value = ActionBannerMessage("Follow-up scheduled in $daysFromNow days.")
        }
    }

    suspend fun ensurePdfExists(quotation: QuotationEntity): Result<File> {
        val existing = if (quotation.pdfFilePath.isNotBlank()) File(quotation.pdfFilePath) else null
        if (existing != null && existing.exists()) {
            return Result.success(existing)
        }
        return repository.regeneratePdf(app, quotation)
    }

    fun regenerateQuotationPdf(quotation: QuotationEntity, onDone: (Result<File>) -> Unit) {
        viewModelScope.launch {
            val res = repository.regeneratePdf(app, quotation)
            res.onFailure {
                _bannerMessage.value = ActionBannerMessage("PDF generation error: ${it.message}", isError = true)
            }
            onDone(res)
        }
    }

    fun deleteQuotation(quotationId: Long) {
        viewModelScope.launch {
            repository.deleteQuotation(quotationId)
            _bannerMessage.value = ActionBannerMessage("Quotation deleted.")
        }
    }
}
